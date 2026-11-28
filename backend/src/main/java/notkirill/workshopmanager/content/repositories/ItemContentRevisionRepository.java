package notkirill.workshopmanager.content.repositories;

import notkirill.workshopmanager.content.models.ItemBytes;
import notkirill.workshopmanager.content.models.ItemContentRevision;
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

    List<ItemContentRevision> findByItemContentIdIn(Collection<Long> itemContentIds);

    Optional<ItemContentRevision> findByItemContentIdAndRevision(long itemContentId, long revision);

    Optional<ItemContentRevision> findFirstByItemContentIdAndUploadedByUserIdIsNullOrderByRevisionDesc(
            long itemContentId);

    List<ItemContentRevision> findByItemContentIdAndUploadedByUserId(long itemContentId, long uploadedByUserId);

    @Query("SELECT COALESCE(MAX(r.revision), 0) FROM ItemContentRevision r WHERE r.itemContentId = :contentId")
    long findMaxRevision(long contentId);

    long countByItemContentId(long itemContentId);

    @Query("""
            SELECT DISTINCT c.internalMetadataId FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id AND r.uploadedByUserId IS NULL
            """)
    List<Long> findInternalIdsWithSharedRevisions();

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
            SELECT new notkirill.workshopmanager.content.models.ItemBytes(c.internalMetadataId, SUM(r.fileSize), COUNT(r))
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
            SELECT new notkirill.workshopmanager.content.models.ItemBytes(c.internalMetadataId, SUM(r.fileSize), COUNT(r))
            FROM ItemContent c, ItemContentRevision r
            WHERE r.itemContentId = c.id
            GROUP BY c.internalMetadataId
            ORDER BY SUM(r.fileSize) DESC
            """)
    List<ItemBytes> sumPerItem(Pageable pageable);
}
