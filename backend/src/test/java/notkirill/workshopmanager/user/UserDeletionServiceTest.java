package notkirill.workshopmanager.user;

import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.exception.UnauthorizedException;
import notkirill.workshopmanager.item.library.ItemCommandService;
import notkirill.workshopmanager.item.organization.group.GroupService;
import notkirill.workshopmanager.item.organization.tag.TagService;
import notkirill.workshopmanager.security.auth.refresh.RefreshTokenService;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class UserDeletionServiceTest {
    private static final long USER = 9;

    private UserService userService;
    private ItemCommandService itemCommandService;
    private UserAccountService accountService;
    private UserDeletionService service;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        itemCommandService = mock(ItemCommandService.class);
        accountService = mock(UserAccountService.class);
        service = new UserDeletionService(userService, itemCommandService, mock(TagService.class),
                                          mock(GroupService.class), mock(RefreshTokenService.class),
                                          mock(UserSecurityCache.class), mock(ContentQuotaService.class),
                                          accountService, mock(PlatformTransactionManager.class));
    }

    private User user(PermissionEnum... permissions) {
        User user = new User("hash", "name", permissions);
        when(userService.require(USER)).thenReturn(user);
        return user;
    }

    @Test
    void userDeletesOwnAccountWithThePassword() {
        User user = user(PermissionEnum.ITEMS_READ);

        service.deleteOwn(USER, "Passw0rd!");

        verify(accountService).requirePassword(user, "Passw0rd!");
        verify(itemCommandService).unregisterAll(USER);
    }

    @Test
    void wrongPasswordKeepsTheAccount() {
        User user = user(PermissionEnum.ITEMS_READ);
        doThrow(new UnauthorizedException("INVALID_PASSWORD", "wrong"))
                .when(accountService).requirePassword(user, "Wrong0ne!");

        assertThatThrownBy(() -> service.deleteOwn(USER, "Wrong0ne!")).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(itemCommandService);
        verify(userService, never()).delete(anyLong());
    }

    @Test
    void administratorsCannotDeleteThemselves() {
        user(PermissionEnum.ITEMS_READ, PermissionEnum.USERS_MANAGE);

        assertThatThrownBy(() -> service.deleteOwn(USER, "Passw0rd!"))
                .isInstanceOfSatisfying(BadRequestException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("SELF_DELETE_ADMIN"));
        verifyNoInteractions(itemCommandService);
    }

    @Test
    void adminPageStillRefusesTheOwnAccount() {
        assertThatThrownBy(() -> service.delete(USER, USER))
                .isInstanceOfSatisfying(BadRequestException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("SELF_DELETE"));
    }
}
