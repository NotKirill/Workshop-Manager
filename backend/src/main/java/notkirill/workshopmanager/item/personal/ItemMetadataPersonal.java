package notkirill.workshopmanager.item.personal;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "item_metadata_personal",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_item_metadata_personal_identity", columnNames = {"user_id", "internal_metadata_id"})
        })
public class ItemMetadataPersonal {
    @Id
    @NotNull
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;

    @NotNull
    @Column(name = "user_id", nullable = false)
    private long userId;

    @NotNull
    @Column(name = "internal_metadata_id", nullable = false)
    private long internalMetadataId;

    @Column(name = "title")
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "user_commentary")
    private String userCommentary;

    @NotNull
    @Column(name = "auto_backup", nullable = false)
    private boolean autoBackup;

    @NotNull
    @Column(name = "keep_backups", nullable = false)
    private boolean keepBackups;

    @NotNull
    @Column(name = "time_registered", nullable = false, updatable = false)
    @CreatedDate
    private OffsetDateTime timeRegistered;

    @Nullable
    @Column(name = "dependencies_need_review", nullable = true)
    private Boolean dependenciesNeedReview;

    protected ItemMetadataPersonal() {
        // Required by JPA
    }

    public ItemMetadataPersonal(long userId, long internalMetadataId, String title, String description,
                                String userCommentary, boolean autoBackup) {
        this.userId = userId;
        this.internalMetadataId = internalMetadataId;
        this.title = title;
        this.description = description;
        this.userCommentary = userCommentary;
        this.autoBackup = autoBackup;
        this.keepBackups = autoBackup;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getInternalMetadataId() {
        return internalMetadataId;
    }

    public void setInternalMetadataId(long internalMetadataId) {
        this.internalMetadataId = internalMetadataId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUserCommentary() {
        return userCommentary;
    }

    public void setUserCommentary(String userCommentary) {
        this.userCommentary = userCommentary;
    }

    public OffsetDateTime getTimeRegistered() {
        return timeRegistered;
    }

    public boolean isAutoBackup() {
        return autoBackup;
    }

    public void setAutoBackup(boolean autoBackup) {
        this.autoBackup = autoBackup;
        if (autoBackup) {
            this.keepBackups = true;
        }
    }

    public boolean isKeepBackups() {
        return keepBackups;
    }

    public void setKeepBackups(boolean keepBackups) {
        this.keepBackups = keepBackups;
        if (!keepBackups) {
            this.autoBackup = false;
        }
    }

    public Boolean getDependenciesNeedReview() {
        return dependenciesNeedReview;
    }

    public void setDependenciesNeedReview(Boolean dependenciesNeedReview) {
        this.dependenciesNeedReview = dependenciesNeedReview;
    }

    @Override
    public String toString() {
        return "ItemMetadataPersonal{" +
                "id=" + id +
                ", userId=" + userId +
                ", internalMetadataId=" + internalMetadataId +
                ", title='" + title + '\'' +
                ", description='" + description + '\'' +
                ", userCommentary='" + userCommentary + '\'' +
                ", autoBackup=" + autoBackup +
                ", timeRegistered=" + timeRegistered +
                ", dependenciesNeedReview=" + dependenciesNeedReview +
                '}';
    }
}
