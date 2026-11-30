package notkirill.workshopmanager.content.web;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ContentUsageResponse(
        @JsonProperty("upload_bytes") long uploadBytes,
        @JsonProperty("kept_bytes") long keptBytes,
        @JsonProperty("dropped_bytes") long droppedBytes,
        @JsonProperty("used_bytes") long usedBytes,
        @JsonProperty("quota_bytes") long quotaBytes
) {
}
