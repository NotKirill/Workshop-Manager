package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StorageCleanupResponse(
        @JsonProperty("revisions") int revisions,
        @JsonProperty("items") int items,
        @JsonProperty("bytes") long bytes
) {
}
