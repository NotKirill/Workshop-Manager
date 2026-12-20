package notkirill.workshopmanager.content.revision;

import notkirill.workshopmanager.content.usage.GameBytes;
import notkirill.workshopmanager.content.usage.ItemBytes;
import notkirill.workshopmanager.storage.UserBytes;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ItemContentRevisionRepository
        extends JpaRepository<ItemContentRevision, ItemContentRevision.CompositeId>,
        JpaSpecificationExecutor<ItemContentRevision> {
    List<ItemContentRevision> findByItemContentIdOrderByRevisionDesc(long itemContentId);

    Optional<ItemContentRevision> findByItemContentIdAndRevision(long itemContentId, long revision);

    Optional<ItemContentRevision> findFirstByItemContentIdAndUploadedByUserIdIsNullOrderByRevisionDesc(
            long itemContentId);

    List<ItemContentRevision> findByItemContentIdAndUploadedByUserId(long itemContentId, long uploadedByUserId);

    @Query("SELECT COALESCE(MAX(r.revision), 0) FROM ItemContentRevision r WHERE r.itemContentId = :contentId")
    long findMaxRevision(long contentId);

    @Query("""
            SELECT DISTINCT c.internalMetadataId FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND r.uploadedByUserId IS NULL
            """)
    List<Long> findInternalIdsWithSharedRevisions();

    @Query("""
            SELECT r FROM ItemContentRevision r
            WHERE r.itemContentId = :contentId AND (r.uploadedByUserId IS NULL OR r.uploadedByUserId = :userId)
            ORDER BY r.revision DESC
            """)
    List<ItemContentRevision> findVisible(long contentId, long userId);

    @Query("""
            SELECT new notkirill.workshopmanager.content.revision.RevisionBrief(
                c.internalMetadataId, COUNT(r), MAX(r.timeCreated))
            FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND c.internalMetadataId IN :internalIds
              AND (r.uploadedByUserId IS NULL OR r.uploadedByUserId = :userId)
            GROUP BY c.internalMetadataId
            """)
    List<RevisionBrief> findBriefs(Collection<Long> internalIds, long userId);

    @Query("""
            SELECT r.revision FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND c.internalMetadataId = :internalId AND r.uploadedByUserId IS NULL
            ORDER BY r.revision DESC
            """)
    List<Long> findSharedRevisionNumbers(long internalId);

    @Query("""
            SELECT COUNT(r) > 0 FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND c.internalMetadataId = :internalId AND r.uploadedByUserId IS NULL
            """)
    boolean existsSharedRevision(long internalId);

    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM ItemContentRevision r WHERE r.uploadedByUserId = :userId")
    long sumUploadedBy(long userId);

    @Query("""
            SELECT COALESCE(SUM(r.fileSize), 0) FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND r.uploadedByUserId IS NULL AND c.internalMetadataId IN :internalIds
            """)
    long sumSharedOf(Collection<Long> internalIds);

    @Query("""
            SELECT new notkirill.workshopmanager.storage.UserBytes(r.uploadedByUserId, SUM(r.fileSize))
            FROM ItemContentRevision r
            WHERE r.uploadedByUserId IS NOT NULL
            GROUP BY r.uploadedByUserId
            """)
    List<UserBytes> sumUploadedPerUser();

    @Query("""
            SELECT new notkirill.workshopmanager.content.usage.ItemBytes(c.internalMetadataId, SUM(r.fileSize), COUNT(r))
            FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND r.uploadedByUserId IS NULL
            GROUP BY c.internalMetadataId
            """)
    List<ItemBytes> sumSharedPerItem();

    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM ItemContentRevision r WHERE r.uploadedByUserId IS NULL")
    long sumShared();

    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM ItemContentRevision r WHERE r.uploadedByUserId IS NOT NULL")
    long sumUploads();

    @Query("""
            SELECT new notkirill.workshopmanager.content.usage.ItemBytes(c.internalMetadataId, SUM(r.fileSize), COUNT(r))
            FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id
            GROUP BY c.internalMetadataId
            ORDER BY SUM(r.fileSize) DESC
            """)
    List<ItemBytes> sumPerItem(Pageable pageable);

    @Query("""
            SELECT new notkirill.workshopmanager.content.usage.GameBytes(
                i.gameId, SUM(r.fileSize), COUNT(DISTINCT c.internalMetadataId))
            FROM ItemContent c, ItemContentRevision r, ItemMetadataInternal i
            WHERE r.itemContentId = c.id AND i.id = c.internalMetadataId
            GROUP BY i.gameId
            ORDER BY SUM(r.fileSize) DESC
            """)
    List<GameBytes> sumPerGame();
}
