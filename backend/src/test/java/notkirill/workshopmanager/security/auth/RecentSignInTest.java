package notkirill.workshopmanager.security.auth;

import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.security.UserPrincipal;
import notkirill.workshopmanager.security.auth.jwt.JwtAuthentication;
import notkirill.workshopmanager.security.auth.jwt.JwtProperties;
import notkirill.workshopmanager.user.dto.UserSecurityDto;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecentSignInTest {
    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private final RecentSignIn recentSignIn = new RecentSignIn(
            new JwtProperties("mBAEd2D1Ce1d6nwGMepFnhOIpJwxQPJskBhcwIcAyW2", 300, Duration.ofMinutes(10)),
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static void signedInAt(Instant authTime) {
        UserPrincipal user = new UserPrincipal(new UserSecurityDto(1L, "hash", null, "name", new PermissionEnum[0], true, true, false));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthentication(user, authTime));
    }

    @Test
    void aSignInFromTheLastMinutesIsEnough() {
        signedInAt(NOW.minus(Duration.ofMinutes(9)));

        assertThatCode(recentSignIn::require).doesNotThrowAnyException();
    }

    @Test
    void anOlderSessionMustSignInAgain() {
        signedInAt(NOW.minus(Duration.ofMinutes(11)));

        assertThatThrownBy(recentSignIn::require)
                .isInstanceOfSatisfying(ForbiddenException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("REAUTHENTICATION_REQUIRED"));
    }

    @Test
    void tokensWithoutSignInTimeMustSignInAgain() {
        signedInAt(null);

        assertThatThrownBy(recentSignIn::require).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void exactlyTenMinutesAgoIsStillRecent() {
        signedInAt(NOW.minus(Duration.ofMinutes(10)));

        assertThatCode(recentSignIn::require).doesNotThrowAnyException();
    }

    @Test
    void requestsWithoutAnAccessTokenMustSignInAgain() {
        assertThatThrownBy(recentSignIn::require).isInstanceOf(ForbiddenException.class);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("someone", null, List.of()));
        assertThatThrownBy(recentSignIn::require).isInstanceOf(ForbiddenException.class);
    }
}
