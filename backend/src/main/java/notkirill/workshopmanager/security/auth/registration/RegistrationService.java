package notkirill.workshopmanager.security.auth.registration;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.Nullable;
import notkirill.workshopmanager.exception.ConflictException;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.ott.OneTimeTokenService;
import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import notkirill.workshopmanager.security.UserDetailsServiceImpl;
import notkirill.workshopmanager.security.auth.AuthNormalizer;
import notkirill.workshopmanager.security.auth.AuthService;
import notkirill.workshopmanager.security.auth.AuthSource;
import notkirill.workshopmanager.security.auth.refresh.ClientInfo;
import notkirill.workshopmanager.user.User;
import notkirill.workshopmanager.user.UserAccountService;
import notkirill.workshopmanager.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
public class RegistrationService {
    private static final String REGISTRATIONS = "workshop.registrations";

    private final RegistrationProperties properties;
    private final UserAccountService accountService;
    private final UserService userService;
    private final OneTimeTokenService tokenService;
    private final AuthService authService;
    private final UserDetailsServiceImpl userDetailsService;
    private final AuthNormalizer normalizer;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    @Autowired
    public RegistrationService(RegistrationProperties properties, UserAccountService accountService,
                               UserService userService, OneTimeTokenService tokenService, AuthService authService,
                               UserDetailsServiceImpl userDetailsService, AuthNormalizer normalizer,
                               MeterRegistry meterRegistry, Clock clock) {
        this.properties = properties;
        this.accountService = accountService;
        this.userService = userService;
        this.tokenService = tokenService;
        this.authService = authService;
        this.userDetailsService = userDetailsService;
        this.normalizer = normalizer;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    public RegistrationResponse registerByUsername(UsernameRegistrationRequest request,
                                                   ClientInfo client) {
        requireOpen(Method.USERNAME);
        String username = normalizer.normalizeUsername(request.username());
        if (ReservedUsernames.isReserved(username)) {
            count(Method.USERNAME, "TAKEN");
            throw new ConflictException("IDENTITY_TAKEN", "This username is already used by another account");
        }
        User user = createAccount(
                Method.USERNAME, username, request.password(),
                Map.of(AuthSource.LOCAL_USERNAME, username)
        );
        return finish(Method.USERNAME, user, client);
    }

    public RegistrationResponse registerBySteam(SteamRegistrationRequest request,
                                                ClientInfo client) {
        requireOpen(Method.STEAM);
        SteamSignupPayload payload = tokenService.consumeToken(request.ott(), SteamSignupPayload.class);
        String name = payload.name() != null ? payload.name() : request.name();
        User user = createAccount(Method.STEAM, name, null, Map.of(AuthSource.STEAM, payload.steamId()));
        return finish(Method.STEAM, user, client);
    }

    public boolean canSignUpBySteam(String steamId) {
        return properties.isOpen() && userService.findIdentity(AuthSource.STEAM, steamId).isEmpty();
    }

    public String issueSteamSignupToken(String steamId, @Nullable String name) {
        return tokenService.generateToken(new SteamSignupPayload(steamId, name), properties.steamSignupTtl());
    }

    private void requireOpen(Method method) {
        if (!properties.isOpen()) {
            count(method, "CLOSED");
            throw new ForbiddenException("REGISTRATION_CLOSED", "Registration is closed");
        }
        long lastHour = userService.countCreatedSince(OffsetDateTime.now(clock).minusHours(1));
        if (lastHour >= properties.maxPerHour()) {
            count(method, "LIMITED");
            throw new RateLimitExceededException(
                    "SIGN_UP_LIMIT",
                    lastHour + " accounts were created in the last hour"
            );
        }
        if (properties.mode() == RegistrationMode.APPROVAL && userService.countPending() >= properties.maxPending()) {
            count(method, "PENDING_FULL");
            throw new RateLimitExceededException(
                    "SIGN_UP_PENDING_LIMIT",
                    properties.maxPending() + " sign-ups are waiting for approval"
            );
        }
    }

    private User createAccount(Method method, String name, @Nullable String password,
                               Map<AuthSource, String> identities) {
        boolean pending = properties.mode() == RegistrationMode.APPROVAL;
        Long quotaBytes = properties.quota() == null ? null : properties.quota().toBytes();
        try {
            return accountService.register(
                    name, password, identities, properties.permissions(), pending,
                    quotaBytes
            );
        } catch (ConflictException e) {
            count(method, "TAKEN");
            throw e;
        }
    }

    private RegistrationResponse finish(Method method, User user, ClientInfo client) {
        if (user.isApprovalPending()) {
            count(method, "PENDING");
            return RegistrationResponse.pending();
        }
        count(method, "ACTIVE");
        UserDetails details = userDetailsService.loadUserByUsername(String.valueOf(user.getId()));
        return RegistrationResponse.active(authService.approveAuthentication(client, details));
    }

    private void count(Method method, String outcome) {
        meterRegistry.counter(REGISTRATIONS, "method", method.name(), "outcome", outcome).increment();
    }

    private enum Method {
        USERNAME, STEAM
    }
}
