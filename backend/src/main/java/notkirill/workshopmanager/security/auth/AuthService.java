package notkirill.workshopmanager.security.auth;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.Nullable;
import notkirill.workshopmanager.exception.UnauthorizedException;
import notkirill.workshopmanager.ott.OneTimeTokenService;
import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import notkirill.workshopmanager.security.AccountPendingException;
import notkirill.workshopmanager.security.AccountStatus;
import notkirill.workshopmanager.security.UserDetailsServiceImpl;
import notkirill.workshopmanager.security.auth.jwt.JwtService;
import notkirill.workshopmanager.security.auth.limit.SignInFailureLimiter;
import notkirill.workshopmanager.security.auth.refresh.ClientInfo;
import notkirill.workshopmanager.security.auth.refresh.NewRefreshTokenDto;
import notkirill.workshopmanager.security.auth.refresh.RefreshToken;
import notkirill.workshopmanager.security.auth.refresh.RefreshTokenService;
import notkirill.workshopmanager.security.auth.web.*;
import notkirill.workshopmanager.user.UserAccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;

@Service
public class AuthService {
    private static final String LOGINS = "workshop.logins";

    private final AuthNormalizer authNormalizer;
    private final AuthValidator authValidator;

    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OneTimeTokenService ottService;

    private final AuthenticationManager authenticationManager;
    private final UserDetailsServiceImpl userDetailsService;
    private final UserAccountService accountService;
    private final SignInFailureLimiter failureLimiter;
    private final MeterRegistry meterRegistry;

    @Autowired
    public AuthService(AuthNormalizer authNormalizer, AuthValidator authValidator, JwtService jwtService,
                       RefreshTokenService refreshTokenService,
                       OneTimeTokenService ottService,
                       AuthenticationManager authenticationManager, UserDetailsServiceImpl userDetailsService,
                       UserAccountService accountService, SignInFailureLimiter failureLimiter,
                       MeterRegistry meterRegistry) {
        this.authNormalizer = authNormalizer;
        this.authValidator = authValidator;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.ottService = ottService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.accountService = accountService;
        this.failureLimiter = failureLimiter;
        this.meterRegistry = meterRegistry;
    }

    private static @Nullable Instant authTimeOf(NewRefreshTokenDto tokenData) {
        OffsetDateTime authenticatedAt = tokenData.tokenEntity().getAuthenticatedAt();
        return authenticatedAt == null ? null : authenticatedAt.toInstant();
    }

    public AuthResponse authenticateByAuthRequest(AuthRequest request, ClientInfo client) {
        try {
            failureLimiter.requireAllowed(client.getIpAddress());
        } catch (RateLimitExceededException e) {
            meterRegistry.counter(LOGINS, "method", "PASSWORD", "outcome", "LIMITED").increment();
            throw e;
        }
        UserDetails user;
        try {
            user = authenticateCounted(request, client);
        } catch (AuthenticationException e) {
            countLogin("PASSWORD", e);
            throw e;
        }
        countLogin("PASSWORD", null);
        return approveAuthentication(client, user);
    }

    public void changePasswordBySignIn(PasswordChangeRequest request, ClientInfo client) {
        failureLimiter.requireAllowed(client.getIpAddress());
        UserDetails user = authenticateCounted(
                new AuthRequest(request.login(), request.currentPassword()), client);
        accountService.resetPassword(Long.parseLong(user.getUsername()), request.newPassword());
    }

    private UserDetails authenticateCounted(AuthRequest request, ClientInfo client) {
        try {
            return authenticate(request);
        } catch (BadCredentialsException e) {
            failureLimiter.recordFailure(client.getIpAddress());
            throw e;
        }
    }

    public AuthResponse authenticateBySignInToken(String ott, ClientInfo client) {
        ApprovedAuthPayload payload = ottService.consumeToken(ott, ApprovedAuthPayload.class);
        return resolveBySource(payload.provider(), payload.providerKey(), client);
    }

    private AuthResponse resolveBySource(AuthSource provider, String providerKey, ClientInfo client) {
        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadByIdentity(provider, providerKey);
        } catch (UsernameNotFoundException _) {
            meterRegistry.counter(LOGINS, "method", provider.name(), "outcome", "NOT_LINKED").increment();
            throw new UnauthorizedException(
                    "ACCOUNT_NOT_LINKED",
                    "This " + provider + " account is not linked to any user. Ask an administrator for access."
            );
        }
        try {
            AccountStatus.requireActive(userDetails);
        } catch (AuthenticationException e) {
            countLogin(provider.name(), e);
            throw e;
        }
        countLogin(provider.name(), null);
        return approveAuthentication(client, userDetails);
    }

    public AuthResponse refresh(RefreshRequest request, ClientInfo client) {
        RefreshToken token = refreshTokenService.getByToken(request.refreshToken());
        refreshTokenService.validateToken(token);

        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(String.valueOf(token.getUserId()));
        } catch (UsernameNotFoundException e) {
            throw new UnauthorizedException("REFRESH_TOKEN_USER_GONE", "Account no longer exists");
        }
        AccountStatus.requireActive(user);

        NewRefreshTokenDto newTokenData = refreshTokenService.rotateToken(
                token,
                client
        );
        String jwt = jwtService.generateToken(user, authTimeOf(newTokenData));
        return new AuthResponse(jwt, newTokenData.token());
    }

    public void logout(LogoutRequest request) {
        RefreshToken token = refreshTokenService.getByToken(request.refreshToken());
        refreshTokenService.validateToken(token);

        refreshTokenService.revokeAllByFamilyId(token.getFamilyId());
    }

    private UserDetails authenticate(AuthRequest request) {
        AuthRequest normalized = preProcessAuthRequest(request);
        Authentication resolvedToken = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalized.login(), normalized.password()));
        return (UserDetails) Objects.requireNonNull(resolvedToken.getPrincipal());
    }

    public AuthResponse approveAuthentication(ClientInfo client, UserDetails user) {
        NewRefreshTokenDto tokenData = refreshTokenService.create(
                Long.valueOf(user.getUsername()),
                client
        );
        String jwt = jwtService.generateToken(user, authTimeOf(tokenData));
        return new AuthResponse(jwt, tokenData.token());
    }

    private void countLogin(String method, @Nullable AuthenticationException failure) {
        String outcome = switch (failure) {
            case null -> "SUCCESS";
            case AccountPendingException _ -> "PENDING";
            case DisabledException _ -> "DISABLED";
            case LockedException _ -> "LOCKED";
            default -> "BAD_CREDENTIALS";
        };
        meterRegistry.counter(LOGINS, "method", method, "outcome", outcome).increment();
    }

    private AuthRequest preProcessAuthRequest(AuthRequest request) {
        String login = request.login();
        String password = authNormalizer.normalizePassword(request.password());

        if (AuthSource.ofLogin(login) == AuthSource.LOCAL_EMAIL) {
            login = authNormalizer.normalizeEmail(login);
            authValidator.validateEmail(login);
        } else {
            login = authNormalizer.normalizeUsername(login);
            authValidator.validateUsername(login);
        }

        authValidator.validatePasswordSignIn(password);

        return new AuthRequest(login, password);
    }
}
