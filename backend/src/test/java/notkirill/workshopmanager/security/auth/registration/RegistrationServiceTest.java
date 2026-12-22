package notkirill.workshopmanager.security.auth.registration;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import notkirill.workshopmanager.exception.ApiException;
import notkirill.workshopmanager.exception.ConflictException;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.exception.UnauthorizedException;
import notkirill.workshopmanager.ott.OneTimeTokenService;
import notkirill.workshopmanager.security.UserDetailsServiceImpl;
import notkirill.workshopmanager.security.auth.AuthNormalizer;
import notkirill.workshopmanager.security.auth.AuthService;
import notkirill.workshopmanager.security.auth.AuthSource;
import notkirill.workshopmanager.security.auth.refresh.ClientInfo;
import notkirill.workshopmanager.security.auth.web.AuthResponse;
import notkirill.workshopmanager.user.User;
import notkirill.workshopmanager.user.UserAccountService;
import notkirill.workshopmanager.user.UserIdentity;
import notkirill.workshopmanager.user.UserService;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.unit.DataSize;

import java.net.InetAddress;
import java.time.*;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RegistrationServiceTest {
    private static final String STEAM_ID = "76561198000000001";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-10-10T12:00:00Z"), ZoneOffset.UTC);

    private UserAccountService accountService;
    private UserService userService;
    private OneTimeTokenService tokenService;
    private AuthService authService;
    private UserDetailsServiceImpl userDetailsService;
    private SimpleMeterRegistry meterRegistry;
    private final ClientInfo client = new ClientInfo(InetAddress.getLoopbackAddress(), "test");

    private static User user(boolean pending) {
        User user = new User("hash", "name", new PermissionEnum[0]);
        user.setApprovalPending(pending);
        user.setEnabled(!pending);
        return user;
    }

    private static UsernameRegistrationRequest usernameRequest(String username) {
        return new UsernameRegistrationRequest(username, "Passw0rd!", true);
    }

    @BeforeEach
    void setUp() {
        accountService = mock(UserAccountService.class);
        userService = mock(UserService.class);
        tokenService = mock(OneTimeTokenService.class);
        authService = mock(AuthService.class);
        userDetailsService = mock(UserDetailsServiceImpl.class);
        meterRegistry = new SimpleMeterRegistry();
    }

    private RegistrationService service(RegistrationMode mode, DataSize quota) {
        RegistrationProperties properties = new RegistrationProperties(mode, null, quota, Duration.ofMinutes(15), 20, 50);
        return new RegistrationService(
                properties, accountService, userService, tokenService, authService,
                userDetailsService, new AuthNormalizer(), meterRegistry, CLOCK
        );
    }

    private double count(String method, String outcome) {
        var counter = meterRegistry.find("workshop.registrations").tag("method", method).tag("outcome", outcome)
                .counter();
        return counter == null ? 0 : counter.count();
    }

    @Test
    void closedRegistrationRefusesBothMethods() {
        RegistrationService service = service(RegistrationMode.CLOSED, null);

        assertThatThrownBy(() -> service.registerByUsername(usernameRequest("someone"), client))
                .isInstanceOfSatisfying(
                        ForbiddenException.class,
                        e -> assertThat(e.getCode()).isEqualTo("REGISTRATION_CLOSED")
                );
        assertThatThrownBy(() -> service.registerBySteam(
                new SteamRegistrationRequest("ott", "Name", true), client))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(accountService, tokenService);
        assertThat(count("USERNAME", "CLOSED")).isEqualTo(1);
    }

    @Test
    void approvalModeCreatesPendingAccountWithoutSession() {
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user(true));

        RegistrationResponse response = service(RegistrationMode.APPROVAL, null)
                .registerByUsername(usernameRequest("  SomeOne "), client);

        assertThat(response).isEqualTo(RegistrationResponse.pending());
        verify(accountService).register(
                "someone", "Passw0rd!", Map.of(AuthSource.LOCAL_USERNAME, "someone"),
                PermissionEnum.DEFAULT_USER, true, null
        );
        verifyNoInteractions(authService);
        assertThat(count("USERNAME", "PENDING")).isEqualTo(1);
    }

    @Test
    void openModeSignsTheNewAccountIn() {
        User user = user(false);
        UserDetails details = mock(UserDetails.class);
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user);
        when(userDetailsService.loadUserByUsername(String.valueOf(user.getId()))).thenReturn(details);
        when(authService.approveAuthentication(client, details)).thenReturn(new AuthResponse("a", "r"));

        RegistrationResponse response = service(RegistrationMode.OPEN, null)
                .registerByUsername(usernameRequest("someone"), client);

        assertThat(response).isEqualTo(new RegistrationResponse(RegistrationResponse.Status.ACTIVE, "a", "r"));
        verify(accountService).register(any(), any(), any(), any(), eq(false), any());
        assertThat(count("USERNAME", "ACTIVE")).isEqualTo(1);
    }

    @Test
    void reservedUsernameLooksTaken() {
        assertThatThrownBy(() -> service(RegistrationMode.OPEN, null)
                .registerByUsername(usernameRequest("Admin"), client))
                .isInstanceOfSatisfying(
                        ConflictException.class,
                        e -> assertThat(e.getCode()).isEqualTo("IDENTITY_TAKEN")
                );
        verifyNoInteractions(accountService);
        assertThat(count("USERNAME", "TAKEN")).isEqualTo(1);
    }

    @Test
    void takenUsernameIsCounted() {
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any()))
                .thenThrow(new ConflictException("IDENTITY_TAKEN", "taken"));

        assertThatThrownBy(() -> service(RegistrationMode.OPEN, null)
                .registerByUsername(usernameRequest("someone"), client))
                .isInstanceOf(ConflictException.class);
        assertThat(count("USERNAME", "TAKEN")).isEqualTo(1);
    }

    @Test
    void configuredQuotaAndPermissionsApply() {
        RegistrationProperties properties = new RegistrationProperties(
                RegistrationMode.APPROVAL, Set.of(PermissionEnum.ITEMS_READ), DataSize.ofMegabytes(5), null, null, null);
        RegistrationService service = new RegistrationService(
                properties, accountService, userService, tokenService, authService, userDetailsService,
                new AuthNormalizer(), meterRegistry, CLOCK
        );
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user(true));

        service.registerByUsername(usernameRequest("someone"), client);

        verify(accountService).register(
                any(), any(), any(), eq(Set.of(PermissionEnum.ITEMS_READ)), eq(true),
                eq(DataSize.ofMegabytes(5).toBytes())
        );
    }

    @Test
    void steamSignUpUsesTheVerifiedSteamIdAndTheTypedNameWhenSteamGaveNone() {
        when(tokenService.consumeToken("ott", SteamSignupPayload.class))
                .thenReturn(new SteamSignupPayload(STEAM_ID, null));
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user(true));

        RegistrationResponse response = service(RegistrationMode.APPROVAL, null)
                .registerBySteam(new SteamRegistrationRequest("ott", "  Display Name ", true), client);

        assertThat(response.status()).isEqualTo(RegistrationResponse.Status.PENDING);
        verify(accountService).register(
                "Display Name", null, Map.of(AuthSource.STEAM, STEAM_ID),
                PermissionEnum.DEFAULT_USER, true, null
        );
        assertThat(count("STEAM", "PENDING")).isEqualTo(1);
    }

    @Test
    void steamSignUpTakesTheNameFromSteam() {
        when(tokenService.consumeToken("ott", SteamSignupPayload.class))
                .thenReturn(new SteamSignupPayload(STEAM_ID, "Rabscuttle"));
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user(true));

        service(RegistrationMode.APPROVAL, null)
                .registerBySteam(new SteamRegistrationRequest("ott", "Typed Name", true), client);

        verify(accountService).register(eq("Rabscuttle"), any(), any(), any(), anyBoolean(), any());
    }

    @Test
    void steamSignUpWithUsedTokenFails() {
        when(tokenService.consumeToken("ott", SteamSignupPayload.class))
                .thenThrow(new UnauthorizedException("INVALID_ONE_TIME_TOKEN", "used"));

        assertThatThrownBy(() -> service(RegistrationMode.OPEN, null)
                .registerBySteam(new SteamRegistrationRequest("ott", "Name", true), client))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("INVALID_ONE_TIME_TOKEN")
                );
        verifyNoInteractions(accountService);
    }

    @Test
    void steamSignUpOnlyForUnknownAccountsWhileOpen() {
        when(userService.findIdentity(AuthSource.STEAM, STEAM_ID)).thenReturn(Optional.empty());
        assertThat(service(RegistrationMode.APPROVAL, null).canSignUpBySteam(STEAM_ID)).isTrue();
        assertThat(service(RegistrationMode.OPEN, null).canSignUpBySteam(STEAM_ID)).isTrue();
        assertThat(service(RegistrationMode.CLOSED, null).canSignUpBySteam(STEAM_ID)).isFalse();

        when(userService.findIdentity(AuthSource.STEAM, STEAM_ID))
                .thenReturn(Optional.of(mock(UserIdentity.class)));
        assertThat(service(RegistrationMode.OPEN, null).canSignUpBySteam(STEAM_ID)).isFalse();
    }

    @Test
    void steamSignUpTokenLivesForTheConfiguredTime() {
        when(tokenService.generateToken(new SteamSignupPayload(STEAM_ID, "Rabscuttle"), Duration.ofMinutes(15)))
                .thenReturn("token");

        assertThat(service(RegistrationMode.OPEN, null).issueSteamSignupToken(STEAM_ID, "Rabscuttle")).isEqualTo("token");
    }

    @Test
    void hourlyLimitStopsSignUpsBeforeAnythingIsUsed() {
        when(userService.countCreatedSince(OffsetDateTime.now(CLOCK).minusHours(1))).thenReturn(20L);
        RegistrationService service = service(RegistrationMode.OPEN, null);

        assertThatThrownBy(() -> service.registerByUsername(usernameRequest("someone"), client))
                .isInstanceOfSatisfying(
                        ApiException.class, e -> {
                            assertThat(e.getCode()).isEqualTo("SIGN_UP_LIMIT");
                            assertThat(e.getStatus().value()).isEqualTo(429);
                        }
                );
        assertThatThrownBy(() -> service.registerBySteam(
                new SteamRegistrationRequest("ott", "Name", true), client))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(accountService, tokenService);
        assertThat(count("USERNAME", "LIMITED")).isEqualTo(1);
    }

    @Test
    void fullApprovalListStopsSignUps() {
        when(userService.countPending()).thenReturn(50L);
        RegistrationService service = service(RegistrationMode.APPROVAL, null);

        assertThatThrownBy(() -> service.registerByUsername(usernameRequest("someone"), client))
                .isInstanceOfSatisfying(
                        ApiException.class, e -> assertThat(e.getCode()).isEqualTo("SIGN_UP_PENDING_LIMIT"));
        verifyNoInteractions(accountService);
        assertThat(count("USERNAME", "PENDING_FULL")).isEqualTo(1);
    }

    @Test
    void openModeIgnoresPendingAccounts() {
        when(userService.countPending()).thenReturn(500L);
        User user = user(false);
        UserDetails details = mock(UserDetails.class);
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user);
        when(userDetailsService.loadUserByUsername(String.valueOf(user.getId()))).thenReturn(details);
        when(authService.approveAuthentication(client, details)).thenReturn(new AuthResponse("a", "r"));

        service(RegistrationMode.OPEN, null).registerByUsername(usernameRequest("someone"), client);

        verify(accountService).register(any(), any(), any(), any(), anyBoolean(), any());
    }

    @Test
    void signUpsBelowTheHourlyLimitPass() {
        when(userService.countCreatedSince(any())).thenReturn(19L);
        when(accountService.register(any(), any(), any(), any(), anyBoolean(), any())).thenReturn(user(true));

        assertThat(service(RegistrationMode.APPROVAL, null)
                           .registerByUsername(usernameRequest("someone"), client).status())
                .isEqualTo(RegistrationResponse.Status.PENDING);
    }
}
