package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserStorageResponse(
        @JsonProperty("user_id") long userId,
        @JsonProperty("name") String name,
        @JsonProperty("upload_bytes") long uploadBytes,
        @JsonProperty("kept_bytes") long keptBytes,
        @JsonProperty("dropped_bytes") long droppedBytes,
        @JsonProperty("media_bytes") long mediaBytes,
        @JsonProperty("quota_bytes") long quotaBytes,
        @JsonProperty("custom_quota") boolean customQuota
) {
}
