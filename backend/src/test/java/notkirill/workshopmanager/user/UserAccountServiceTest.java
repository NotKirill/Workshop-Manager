package notkirill.workshopmanager.user;

import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.exception.ConflictException;
import notkirill.workshopmanager.exception.UnauthorizedException;
import notkirill.workshopmanager.security.auth.AuthNormalizer;
import notkirill.workshopmanager.security.auth.AuthSource;
import notkirill.workshopmanager.security.auth.AuthValidator;
import notkirill.workshopmanager.security.auth.refresh.RefreshTokenService;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class UserAccountServiceTest {
    private static final long USER = 5;

    private UserService userService;
    private UserSecurityCache securityCache;
    private ContentQuotaService quotaService;
    private UserAccountService service;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        securityCache = mock(UserSecurityCache.class);
        quotaService = mock(ContentQuotaService.class);
        service = new UserAccountService(userService, mock(RefreshTokenService.class), securityCache,
                                         new AuthNormalizer(), new AuthValidator(), new BCryptPasswordEncoder(4),
                                         quotaService);
        when(userService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static User pendingUser() {
        User user = new User(null, "name", new PermissionEnum[0]);
        user.setEnabled(false);
        user.setApprovalPending(true);
        return user;
    }

    @Test
    void pendingRegistrationIsDisabledUntilApproved() {
        User user = service.register("someone", "Passw0rd!", Map.of(AuthSource.LOCAL_USERNAME, "someone"),
                                     PermissionEnum.DEFAULT_USER, true, null);

        assertThat(user.isApprovalPending()).isTrue();
        assertThat(user.isEnabled()).isFalse();
        verify(userService, times(1)).save(any());
        verifyNoInteractions(quotaService);
    }

    @Test
    void activeRegistrationGetsTheConfiguredQuota() {
        User user = service.register("someone", "Passw0rd!", Map.of(AuthSource.LOCAL_USERNAME, "someone"),
                                     Set.of(PermissionEnum.ITEMS_READ), false, 1024L);

        assertThat(user.isApprovalPending()).isFalse();
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getPermissions()).containsExactly(PermissionEnum.ITEMS_READ);
        verify(quotaService).setQuota(anyLong(), eq(1024L));
    }

    @Test
    void approvalEnablesTheAccount() {
        User user = pendingUser();
        when(userService.require(USER)).thenReturn(user);

        service.approve(USER);

        assertThat(user.isApprovalPending()).isFalse();
        assertThat(user.isEnabled()).isTrue();
        verify(securityCache).evict(USER);
    }

    @Test
    void onlyPendingAccountsCanBeApproved() {
        User disabled = new User("hash", "name", new PermissionEnum[0]);
        disabled.setEnabled(false);
        when(userService.require(USER)).thenReturn(disabled);

        assertThatThrownBy(() -> service.approve(USER))
                .isInstanceOfSatisfying(ConflictException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("USER_NOT_PENDING"));
        assertThat(disabled.isEnabled()).isFalse();
    }

    @Test
    void enablingByHandEndsThePendingApproval() {
        User user = pendingUser();
        when(userService.require(USER)).thenReturn(user);

        service.update(1, USER, null, true, null, null);

        assertThat(user.isApprovalPending()).isFalse();
        assertThat(user.isEnabled()).isTrue();
    }

    @Test
    void otherChangesKeepThePendingApproval() {
        User user = pendingUser();
        when(userService.require(USER)).thenReturn(user);

        service.update(1, USER, "new name", null, null, Set.of(PermissionEnum.ITEMS_READ));

        assertThat(user.isApprovalPending()).isTrue();
        assertThat(user.isEnabled()).isFalse();
    }

    @Test
    void passwordCheckRefusesWrongOrMissingPassword() {
        User user = new User(new BCryptPasswordEncoder(4).encode("Passw0rd!"), "name", new PermissionEnum[0]);

        service.requirePassword(user, "Passw0rd!");
        assertThatThrownBy(() -> service.requirePassword(user, "Wrong0ne!"))
                .isInstanceOfSatisfying(UnauthorizedException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("INVALID_PASSWORD"));
        assertThatThrownBy(() -> service.requirePassword(user, null)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void accountWithoutPasswordHasNothingToCheck() {
        User steamOnly = new User(null, "name", new PermissionEnum[0]);

        assertThatCode(() -> service.requirePassword(steamOnly, null)).doesNotThrowAnyException();
    }

    @Test
    void noNewEmailSignIns() {
        assertThatThrownBy(() -> service.create("someone", "Passw0rd!", Map.of(AuthSource.LOCAL_EMAIL, "a@example.org"),
                                                PermissionEnum.DEFAULT_USER))
                .isInstanceOfSatisfying(BadRequestException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("EMAIL_SIGN_IN_DISABLED"));
        when(userService.require(USER)).thenReturn(new User("hash", "name", new PermissionEnum[0]));
        assertThatThrownBy(() -> service.setIdentity(USER, AuthSource.LOCAL_EMAIL, "a@example.org"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void usersCannotRenameThemselvesToAReservedUsername() {
        when(userService.findIdentity(USER, AuthSource.LOCAL_USERNAME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setOwnIdentity(USER, AuthSource.LOCAL_USERNAME, " Admin "))
                .isInstanceOfSatisfying(ConflictException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("IDENTITY_TAKEN"));
        verify(userService, never()).saveIdentity(any());
    }

    @Test
    void administratorsMaySetAReservedUsername() {
        when(userService.require(USER)).thenReturn(new User("hash", "name", new PermissionEnum[0]));
        when(userService.findIdentity(AuthSource.LOCAL_USERNAME, "admin")).thenReturn(Optional.empty());
        when(userService.findIdentity(USER, AuthSource.LOCAL_USERNAME)).thenReturn(Optional.empty());
        when(userService.saveIdentity(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserIdentity saved = service.setIdentity(USER, AuthSource.LOCAL_USERNAME, "admin");

        assertThat(saved.getProviderKey()).isEqualTo("admin");
    }
}
