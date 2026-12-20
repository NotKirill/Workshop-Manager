package notkirill.workshopmanager.user.web;

import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.exception.UnauthorizedException;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.ott.OneTimeTokenService;
import notkirill.workshopmanager.security.UserPrincipal;
import notkirill.workshopmanager.security.auth.AuthSource;
import notkirill.workshopmanager.security.auth.RecentSignIn;
import notkirill.workshopmanager.security.auth.limit.SignInFailureLimiter;
import notkirill.workshopmanager.security.auth.refresh.ClientInfo;
import notkirill.workshopmanager.security.auth.provider.steam.ApprovedSteamLinkPayload;
import notkirill.workshopmanager.security.auth.provider.steam.SteamOpenIdService;
import notkirill.workshopmanager.user.User;
import notkirill.workshopmanager.user.UserAccountService;
import notkirill.workshopmanager.user.UserDeletionService;
import notkirill.workshopmanager.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserWebService {
    private final UserService userService;
    private final UserAccountService accountService;
    private final PersonalItemService personalItemService;
    private final OneTimeTokenService oneTimeTokenService;
    private final SteamOpenIdService steamOpenIdService;
    private final UserDeletionService deletionService;
    private final RecentSignIn recentSignIn;
    private final SignInFailureLimiter failureLimiter;

    @Autowired
    public UserWebService(UserService userService, UserAccountService accountService,
                          PersonalItemService personalItemService, OneTimeTokenService oneTimeTokenService,
                          SteamOpenIdService steamOpenIdService, UserDeletionService deletionService,
                          RecentSignIn recentSignIn, SignInFailureLimiter failureLimiter) {
        this.userService = userService;
        this.accountService = accountService;
        this.personalItemService = personalItemService;
        this.oneTimeTokenService = oneTimeTokenService;
        this.steamOpenIdService = steamOpenIdService;
        this.deletionService = deletionService;
        this.recentSignIn = recentSignIn;
        this.failureLimiter = failureLimiter;
    }

    public ProfileResponse getCurrentUser(UserPrincipal principal) {
        User user = userService.require(principal.getUserId());
        return new ProfileResponse(
                user.getId(),
                user.getName(),
                user.getTimeCreated(),
                user.getPasswordHash() != null,
                userService.getPermissions(user).stream().map(PermissionInfoResponse::of).toList(),
                userService.getIdentities(user.getId()).stream()
                        .map(identity -> new IdentityResponse(identity.getProvider(), identity.getProviderKey()))
                        .toList(),
                personalItemService.countOfUser(user.getId())
        );
    }

    public void deleteAccount(UserPrincipal principal, String password, ClientInfo client) {
        if (userService.require(principal.getUserId()).getPasswordHash() == null) {
            recentSignIn.require();
            deletionService.deleteOwn(principal.getUserId(), password);
            return;
        }
        checkingPassword(client, () -> deletionService.deleteOwn(principal.getUserId(), password));
    }

    public ProfileResponse rename(UserPrincipal principal, String name) {
        accountService.rename(principal.getUserId(), name);
        return getCurrentUser(principal);
    }

    public void changePassword(UserPrincipal principal, ChangePasswordRequest request, ClientInfo client) {
        Runnable change = () -> accountService.changeOwnPassword(
                principal.getUserId(), request.currentPassword(), request.newPassword(),
                request.refreshToken()
        );
        if (userService.require(principal.getUserId()).getPasswordHash() == null) {
            recentSignIn.require();
            change.run();
            return;
        }
        checkingPassword(client, change);
    }

    private void checkingPassword(ClientInfo client, Runnable passwordCheck) {
        failureLimiter.requireAllowed(client.getIpAddress());
        try {
            passwordCheck.run();
        } catch (UnauthorizedException e) {
            if ("INVALID_PASSWORD".equals(e.getCode())) {
                failureLimiter.recordFailure(client.getIpAddress());
            }
            throw e;
        }
    }

    public ProfileResponse setLocalIdentity(UserPrincipal principal, AuthSource provider, String key) {
        if (provider == AuthSource.STEAM) {
            throw new BadRequestException("STEAM_LINK_REQUIRED", "Steam accounts are linked through Steam sign-in");
        }
        recentSignIn.require();
        accountService.setOwnIdentity(principal.getUserId(), provider, key);
        return getCurrentUser(principal);
    }

    public String createSteamLinkUrl(UserPrincipal principal) {
        recentSignIn.require();
        return steamOpenIdService.constructLinkRedirect(principal.getUserId());
    }

    public ProfileResponse linkSteam(UserPrincipal principal, String ott) {
        ApprovedSteamLinkPayload payload = oneTimeTokenService.consumeToken(ott, ApprovedSteamLinkPayload.class);
        if (payload.userId() != principal.getUserId()) {
            throw new ForbiddenException("STEAM_LINK_FOREIGN", "This Steam link was started by another user");
        }
        accountService.setIdentity(principal.getUserId(), AuthSource.STEAM, payload.steamId());
        return getCurrentUser(principal);
    }

    public ProfileResponse removeIdentity(UserPrincipal principal, AuthSource provider) {
        recentSignIn.require();
        accountService.removeIdentity(principal.getUserId(), provider);
        return getCurrentUser(principal);
    }
}
