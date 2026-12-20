package notkirill.workshopmanager.item.personal;

import notkirill.workshopmanager.modspace.ModspaceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ItemMetadataPersonalRepository extends JpaRepository<ItemMetadataPersonal, Long>,
        JpaSpecificationExecutor<ItemMetadataPersonal> {
    List<ItemMetadataPersonal> findByInternalMetadataId(long internalMetadataId);

    Optional<ItemMetadataPersonal> findByInternalMetadataIdAndUserId(long internalMetadataId, long userId);

    Optional<ItemMetadataPersonal> findByIdAndUserId(long id, long userId);

    List<ItemMetadataPersonal> findByUserIdAndIdIn(long userId, Collection<Long> ids);

    long countByUserIdAndIdIn(long userId, Collection<Long> ids);

    List<ItemMetadataPersonal> findByUserIdAndInternalMetadataIdIn(long userId, Collection<Long> internalMetadataIds);

    List<ItemMetadataPersonal> findByUserId(long userId);

    boolean existsByInternalMetadataId(long internalMetadataId);

    long countByUserId(long userId);

    @Query("""
            SELECT new notkirill.workshopmanager.item.personal.UserItemCount(p.userId, COUNT(p))
            FROM ItemMetadataPersonal p GROUP BY p.userId
            """)
    List<UserItemCount> countPerUser();

    @Query("SELECT p.userId FROM ItemMetadataPersonal p WHERE p.internalMetadataId = :internalId AND p.autoBackup")
    List<Long> findAutoBackupUserIds(long internalId);

    @Query("SELECT p.internalMetadataId FROM ItemMetadataPersonal p WHERE p.userId = :userId AND p.keepBackups")
    List<Long> findKeptInternalIdsOf(long userId);

    @Query("""
            SELECT new notkirill.workshopmanager.item.personal.UserKeptItem(p.userId, p.internalMetadataId)
            FROM ItemMetadataPersonal p
            WHERE p.keepBackups
            """)
    List<UserKeptItem> findAllKeptItems();

    @Query("SELECT DISTINCT p.internalMetadataId FROM ItemMetadataPersonal p WHERE p.keepBackups")
    List<Long> findAllKeptInternalIds();

    @Query("SELECT p.userId FROM ItemMetadataPersonal p WHERE p.internalMetadataId = :internalId AND p.keepBackups")
    List<Long> findKeeperIds(long internalId);

    @Query("""
            SELECT DISTINCT p.internalMetadataId FROM ItemMetadataPersonal p
            WHERE p.internalMetadataId IN :internalIds AND p.keepBackups
            """)
    List<Long> findKeptInternalIds(Collection<Long> internalIds);

    boolean existsByInternalMetadataIdAndKeepBackupsTrue(long internalMetadataId);

    @Query("""
            SELECT new notkirill.workshopmanager.item.personal.ItemUserCounts(
                p.internalMetadataId, COUNT(p), SUM(CASE WHEN p.keepBackups THEN 1L ELSE 0L END))
            FROM ItemMetadataPersonal p WHERE p.internalMetadataId IN :internalIds GROUP BY p.internalMetadataId
            """)
    List<ItemUserCounts> countUsersAndKeepers(Collection<Long> internalIds);

    @Transactional
    @Modifying
    @Query("UPDATE ItemMetadataPersonal p SET p.autoBackup = false WHERE p.internalMetadataId = :internalId")
    int disableAutoBackup(long internalId);

    long countByInternalMetadataId(long internalMetadataId);

    @Query("""
            SELECT COUNT(p) FROM ItemMetadataPersonal p, ItemMetadataInternal i
            WHERE i.id = p.internalMetadataId AND p.userId = :userId AND p.timeRegistered >= :since
              AND i.sourceModspace <> :excludedModspace
            """)
    long countRegisteredSince(long userId, OffsetDateTime since, ModspaceType excludedModspace);

    @Transactional
    @Modifying
    @Query("""
            UPDATE ItemMetadataPersonal p SET p.dependenciesNeedReview = false
            WHERE p.id IN :ids AND p.dependenciesNeedReview IS NULL
            """)
    int trackDependencies(Collection<Long> ids);

    @Transactional
    @Modifying
    @Query("""
            UPDATE ItemMetadataPersonal p SET p.dependenciesNeedReview = true
            WHERE p.internalMetadataId = :internalId AND p.dependenciesNeedReview IS NOT NULL
            """)
    int requestDependencyReview(long internalId);
}
