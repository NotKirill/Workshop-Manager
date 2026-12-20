package notkirill.workshopmanager.game.repositories;

import notkirill.workshopmanager.game.models.GameMetadata;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GameMetadataRepository extends JpaRepository<GameMetadata, Long> {
    Optional<GameMetadata> findFirstByNameIgnoreCase(String name);

    List<GameMetadata> findAllByOrderByNameAsc();

    List<GameMetadata> findByIdInOrderByNameAsc(Collection<Long> ids);

    @Query("""
            SELECT g FROM GameMetadata g
            WHERE g.id <> -1 AND LOWER(g.name) LIKE :pattern ESCAPE '\\'
              AND (EXISTS (SELECT 1 FROM GameToModspaceId m WHERE m.gameId = g.id)
                   OR EXISTS (SELECT 1 FROM ItemMetadataPersonal p, ItemMetadataInternal i
                              WHERE i.id = p.internalMetadataId AND i.gameId = g.id AND p.userId = :userId))
            ORDER BY CASE WHEN LOWER(g.name) = :exact THEN 0 ELSE 1 END, g.name
            """)
    List<GameMetadata> searchPickable(long userId, String pattern, String exact, Pageable pageable);

    @Query("""
            SELECT COUNT(g) > 0 FROM GameMetadata g
            WHERE g.id = :gameId
              AND (EXISTS (SELECT 1 FROM GameToModspaceId m WHERE m.gameId = g.id)
                   OR EXISTS (SELECT 1 FROM ItemMetadataPersonal p, ItemMetadataInternal i
                              WHERE i.id = p.internalMetadataId AND i.gameId = g.id AND p.userId = :userId))
            """)
    boolean isPickable(long userId, long gameId);

    List<GameMetadata> findByNameRequestedAtIsNotNullOrderByNameRequestedAtAsc(Pageable pageable);

    long countByNameRequestedAtIsNotNull();

    @Modifying
    @Query("UPDATE GameMetadata g SET g.nameRequestedAt = NULL WHERE g.id = :gameId "
            + "AND g.nameRequestedAt IS NOT NULL")
    int clearNameRequest(long gameId);

    @Modifying
    @Query("UPDATE GameMetadata g SET g.nameRequestedAt = :now WHERE g.id = :gameId "
            + "AND g.nameRequestedAt IS NOT NULL")
    int requeueNameRequest(long gameId, OffsetDateTime now);
}
