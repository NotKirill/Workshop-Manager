package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StorageOverviewResponse(
        @JsonProperty("shared_backup_bytes") long sharedBackupBytes,
        @JsonProperty("upload_bytes") long uploadBytes,
        @JsonProperty("source_media_bytes") long sourceMediaBytes,
        @JsonProperty("own_media_bytes") long ownMediaBytes,
        @JsonProperty("default_quota_bytes") long defaultQuotaBytes,
        @JsonProperty("max_backup_size_bytes") long maxBackupSizeBytes,
        @JsonProperty("auto_backup_enabled") boolean autoBackupEnabled,
        @JsonProperty("orphaned_items") long orphanedItems,
        @JsonProperty("orphan_grace_days") long orphanGraceDays
) {
}
