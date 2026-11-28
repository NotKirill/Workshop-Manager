package notkirill.workshopmanager.content.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "content_quotas")
public class ContentQuota {
    @Id
    @NotNull
    @Column(name = "user_id", nullable = false)
    private long userId;

    @NotNull
    @Column(name = "max_bytes", nullable = false)
    private long maxBytes;

    protected ContentQuota() {
        // Required by JPA
    }

    public ContentQuota(long userId, long maxBytes) {
        this.userId = userId;
        this.maxBytes = maxBytes;
    }

    public long getUserId() {
        return userId;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public void setMaxBytes(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    @Override
    public String toString() {
        return "ContentQuota{userId=" + userId + ", maxBytes=" + maxBytes + '}';
    }
}
