package notkirill.workshopmanager.content.orphan;

import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

@Entity
@Table(name = "content_orphans")
public class ContentOrphan {
    @Id
    @NotNull
    @Column(name = "internal_metadata_id", nullable = false)
    private long internalMetadataId;

    @NotNull
    @Column(name = "orphaned_at", nullable = false)
    private OffsetDateTime orphanedAt;

    @Nullable
    @Column(name = "dropped_by_user_id")
    private Long droppedByUserId;

    protected ContentOrphan() {
        // Required by JPA
    }

    public ContentOrphan(long internalMetadataId, OffsetDateTime orphanedAt) {
        this.internalMetadataId = internalMetadataId;
        this.orphanedAt = orphanedAt;
    }

    public long getInternalMetadataId() {
        return internalMetadataId;
    }

    public OffsetDateTime getOrphanedAt() {
        return orphanedAt;
    }

    @Nullable
    public Long getDroppedByUserId() {
        return droppedByUserId;
    }

    public void setDroppedByUserId(@Nullable Long droppedByUserId) {
        this.droppedByUserId = droppedByUserId;
    }

    @Override
    public String toString() {
        return "ContentOrphan{internalMetadataId=" + internalMetadataId + ", orphanedAt=" + orphanedAt
                + ", droppedByUserId=" + droppedByUserId + '}';
    }
}
