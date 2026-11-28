package notkirill.workshopmanager.content.orphan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.List;

public interface ContentOrphanRepository extends JpaRepository<ContentOrphan, Long> {
    List<ContentOrphan> findByDroppedByUserId(long droppedByUserId);

    List<ContentOrphan> findByDroppedByUserIdIsNotNull();

    @Query(value = """
            SELECT * FROM content_orphans
            WHERE orphaned_at < :orphanedBefore
            ORDER BY orphaned_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<ContentOrphan> claimExpired(OffsetDateTime orphanedBefore, int limit);
}
