package notkirill.workshopmanager.security;

import notkirill.workshopmanager.security.auth.AuthSource;
import notkirill.workshopmanager.user.dto.UserSecurityDto;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PendingAccountSignInTest {
    private static final String LOGIN = "someone";
    private static final String PASSWORD = "Passw0rd!";

    private BCryptPasswordEncoder encoder;
    private UserDetailsServiceImpl userDetailsService;
    private AuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder(4);
        userDetailsService = mock(UserDetailsServiceImpl.class);
        provider = new SecurityConfig().authenticationProvider(userDetailsService, encoder);
    }

    private void account(boolean enabled, Boolean approvalPending) {
        UserSecurityDto dto = new UserSecurityDto(
                1L, encoder.encode(PASSWORD), null, "name",
                new PermissionEnum[0], enabled, true, approvalPending
        );
        when(userDetailsService.loadByIdentity(AuthSource.LOCAL_USERNAME, LOGIN)).thenReturn(new UserPrincipal(dto));
    }

    @Test
    void pendingAccountWithRightPasswordIsPending() {
        account(false, true);

        assertThatThrownBy(() -> provider.authenticate(new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD)))
                .isInstanceOf(AccountPendingException.class);
    }

    @Test
    void pendingAccountWithWrongPasswordLooksLikeAnyFailure() {
        account(false, true);

        assertThatThrownBy(() -> provider.authenticate(new UsernamePasswordAuthenticationToken(LOGIN, "Wrong0ne!")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void disabledAccountStaysDisabled() {
        account(false, null);

        assertThatThrownBy(() -> provider.authenticate(new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD)))
                .isInstanceOf(DisabledException.class);
    }
}
