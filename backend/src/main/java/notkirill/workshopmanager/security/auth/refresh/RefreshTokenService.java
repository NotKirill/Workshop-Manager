package notkirill.workshopmanager.security.auth.refresh;

import jakarta.annotation.Nullable;
import notkirill.workshopmanager.common.Hashes;
import notkirill.workshopmanager.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private final RefreshTokenProperties properties;
    private final RefreshTokenRepository repository;

    private final SecureRandom secureRandom;
    private final Clock clock;

    @Autowired
    public RefreshTokenService(RefreshTokenProperties properties, RefreshTokenRepository repository,
                               SecureRandom secureRandom, Clock clock) {
        this.properties = properties;
        this.repository = repository;
        this.secureRandom = secureRandom;
        this.clock = clock;
    }

    public RefreshToken getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(NoSuchElementException::new);
    }

    public RefreshToken getByToken(String token) {
        String tokenHash = getTokenHash(token);

        return repository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("REFRESH_TOKEN_UNKNOWN", "Unknown refresh token"));
    }

    @Transactional
    public NewRefreshTokenDto create(Long userId, ClientInfo clientInfo) {
        return create(userId, UUID.randomUUID(), OffsetDateTime.now(clock), clientInfo);
    }

    private NewRefreshTokenDto create(Long userId, UUID familyId, @Nullable OffsetDateTime authenticatedAt,
                                      ClientInfo clientInfo) {
        String token = generateToken();
        String tokenHash = getTokenHash(token);

        RefreshToken tokenEntity = new RefreshToken(
                userId, familyId, tokenHash,
                OffsetDateTime.now(clock).plusSeconds(properties.expirationSeconds()), authenticatedAt, clientInfo
        );
        repository.save(tokenEntity);

        return new NewRefreshTokenDto(tokenEntity, token);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public void validateToken(RefreshToken tokenEntity) {
        boolean expired = tokenEntity.getExpiresAt().isBefore(OffsetDateTime.now(clock));
        boolean revoked = tokenEntity.getRevokedAt() != null;
        boolean reused = tokenEntity.getReplacedBy() != null;

        if (expired) {
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token has expired.");
        }

        if (revoked) {
            if (reused) {
                revokeAllByFamilyId(tokenEntity.getFamilyId());
                throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Refresh token has reused.");
            }

            throw new UnauthorizedException("REFRESH_TOKEN_REVOKED", "Refresh token has revoked.");
        }
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public NewRefreshTokenDto rotateToken(RefreshToken tokenEntity, ClientInfo clientInfo) {
        validateToken(tokenEntity);
        if (repository.revokeIfActive(tokenEntity.getId(), OffsetDateTime.now(clock)) == 0) {
            revokeAllByFamilyId(tokenEntity.getFamilyId());
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Refresh token has reused.");
        }
        NewRefreshTokenDto newTokenData = create(
                tokenEntity.getUserId(), tokenEntity.getFamilyId(), tokenEntity.getAuthenticatedAt(), clientInfo);
        repository.setReplacedBy(tokenEntity.getId(), newTokenData.tokenEntity().getId());
        return newTokenData;
    }

    @Transactional
    public void revokeAllByUserId(long userId) {
        repository.revokeOfUser(userId, OffsetDateTime.now(clock));
    }

    @Transactional
    public void revokeOtherSessions(long userId, String currentToken) {
        Optional<UUID> keptFamilyId = Optional.ofNullable(currentToken)
                .flatMap(token -> repository.findByTokenHash(getTokenHash(token)))
                .filter(token -> token.getUserId() == userId)
                .map(RefreshToken::getFamilyId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (keptFamilyId.isPresent()) {
            repository.revokeOfUserExceptFamily(userId, keptFamilyId.get(), now);
        } else {
            repository.revokeOfUser(userId, now);
        }
    }

    public void deleteAllByUserId(long userId) {
        repository.deleteByUserId(userId);
    }

    @Transactional
    public void revokeAllByFamilyId(UUID familyId) {
        repository.revokeFamily(familyId, OffsetDateTime.now(clock));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String getTokenHash(String token) {
        return Hashes.sha256Hex(token);
    }
}
