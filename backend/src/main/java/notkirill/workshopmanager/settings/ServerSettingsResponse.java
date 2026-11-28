package notkirill.workshopmanager.settings;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ServerSettingsResponse(
        @JsonProperty("auto_backup_enabled") boolean autoBackupEnabled,
        @JsonProperty("max_revisions_limit") short maxRevisionsLimit
) {
}
