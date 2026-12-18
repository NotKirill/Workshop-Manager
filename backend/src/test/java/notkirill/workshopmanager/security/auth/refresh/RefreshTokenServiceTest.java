package notkirill.workshopmanager.security.auth.refresh;

import notkirill.workshopmanager.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2020-10-10T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final long USER = 7;

    private RefreshTokenRepository repository;
    private RefreshTokenService service;
    private ClientInfo clientInfo;

    private static RefreshToken activeToken(UUID id, UUID familyId) {
        RefreshToken token = mock(RefreshToken.class);
        when(token.getId()).thenReturn(id);
        when(token.getUserId()).thenReturn(USER);
        when(token.getFamilyId()).thenReturn(familyId);
        when(token.getExpiresAt()).thenReturn(NOW.plusDays(1));
        return token;
    }

    @BeforeEach
    void setUp() {
        repository = mock(RefreshTokenRepository.class);
        service = new RefreshTokenService(
                new RefreshTokenProperties(3600, null), repository, new SecureRandom(),
                CLOCK
        );
        clientInfo = new ClientInfo(InetAddress.getLoopbackAddress(), "test");
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void aNewSessionRecordsItsSignInTime() {
        NewRefreshTokenDto created = service.create(USER, clientInfo);

        assertThat(created.tokenEntity().getAuthenticatedAt()).isEqualTo(NOW);
    }

    @Test
    void rotationLinksTheOldTokenToTheNewOneAndKeepsTheSignInTime() {
        UUID id = UUID.randomUUID();
        UUID family = UUID.randomUUID();
        RefreshToken old = activeToken(id, family);
        when(old.getAuthenticatedAt()).thenReturn(NOW.minusDays(2));
        when(repository.revokeIfActive(id, NOW)).thenReturn(1);

        NewRefreshTokenDto created = service.rotateToken(old, clientInfo);

        assertThat(created.tokenEntity().getFamilyId()).isEqualTo(family);
        assertThat(created.tokenEntity().getAuthenticatedAt()).isEqualTo(NOW.minusDays(2));
        verify(repository).setReplacedBy(eq(id), any());
        verify(repository, never()).revokeFamily(any(), any());
    }

    @Test
    void parallelRotationOfTheSameTokenIsReuse() {
        UUID id = UUID.randomUUID();
        UUID family = UUID.randomUUID();
        when(repository.revokeIfActive(id, NOW)).thenReturn(0);

        assertThatThrownBy(() -> service.rotateToken(activeToken(id, family), clientInfo))
                .isInstanceOfSatisfying(
                        UnauthorizedException.class,
                        e -> assertThat(e.getCode()).isEqualTo("REFRESH_TOKEN_REUSED")
                );

        verify(repository).revokeFamily(family, NOW);
        verify(repository, never()).save(any());
        verify(repository, never()).setReplacedBy(any(), any());
    }

    @Test
    void passwordChangeKeepsOnlyTheCurrentSession() {
        UUID family = UUID.randomUUID();
        RefreshToken current = activeToken(UUID.randomUUID(), family);
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(current));

        service.revokeOtherSessions(USER, "current-token");

        verify(repository).revokeOfUserExceptFamily(USER, family, NOW);
        verify(repository, never()).revokeOfUser(anyLong(), any());
    }

    @Test
    void foreignCurrentTokenRevokesEverySession() {
        RefreshToken foreign = activeToken(UUID.randomUUID(), UUID.randomUUID());
        when(foreign.getUserId()).thenReturn(USER + 1);
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(foreign));

        service.revokeOtherSessions(USER, "someone-elses-token");

        verify(repository).revokeOfUser(USER, NOW);
    }
}
