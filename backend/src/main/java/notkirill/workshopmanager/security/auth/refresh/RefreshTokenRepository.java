package notkirill.workshopmanager.security.auth.refresh;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByExpiresAtLessThan(OffsetDateTime expiresAt);

    List<RefreshToken> findByReplacedByNotNull();

    long deleteByExpiresAtLessThan(OffsetDateTime expiresAt);

    long deleteByUserId(long userId);

    @Modifying
    @Query("UPDATE RefreshToken t SET t.revokedAt = :now WHERE t.id = :id AND t.revokedAt IS NULL")
    int revokeIfActive(UUID id, OffsetDateTime now);

    @Modifying
    @Query("UPDATE RefreshToken t SET t.replacedBy = :replacedBy WHERE t.id = :id")
    int setReplacedBy(UUID id, UUID replacedBy);

    @Modifying
    @Query("UPDATE RefreshToken t SET t.revokedAt = :now WHERE t.familyId = :familyId AND t.revokedAt IS NULL")
    int revokeFamily(UUID familyId, OffsetDateTime now);

    @Modifying
    @Query("UPDATE RefreshToken t SET t.revokedAt = :now WHERE t.userId = :userId AND t.revokedAt IS NULL")
    int revokeOfUser(long userId, OffsetDateTime now);

    @Modifying
    @Query("""
            UPDATE RefreshToken t SET t.revokedAt = :now
            WHERE t.userId = :userId AND t.familyId <> :keptFamilyId AND t.revokedAt IS NULL
            """)
    int revokeOfUserExceptFamily(long userId, UUID keptFamilyId, OffsetDateTime now);
}
