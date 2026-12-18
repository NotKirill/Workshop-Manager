package notkirill.workshopmanager.security.auth.jwt;

import notkirill.workshopmanager.security.UserPrincipal;
import notkirill.workshopmanager.user.dto.UserSecurityDto;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private final JwtService jwtService = new JwtService(
            new JwtProperties("mBAEd2D1Ce1d6nwGMepFnhOIpJwxQPJskBhcwIcAyW2", 300, null));
    private final UserPrincipal user = new UserPrincipal(
            new UserSecurityDto(4L, "hash", null, "name", new PermissionEnum[0], true, true, false));

    @Test
    void theSignInTimeTravelsInTheToken() {
        Instant signedIn = Instant.parse("2026-12-06T11:55:00Z");

        JwtPayload payload = jwtService.extractPayload(jwtService.generateToken(user, signedIn));

        assertThat(payload.sub()).isEqualTo("4");
        assertThat(payload.authTime()).isEqualTo(signedIn);
    }

    @Test
    void sessionsFromBeforeTheClaimHaveNoSignInTime() {
        JwtPayload payload = jwtService.extractPayload(jwtService.generateToken(user, null));

        assertThat(payload.authTime()).isNull();
    }
}
