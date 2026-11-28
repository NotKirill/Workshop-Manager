package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GameStorageResponse(
        @JsonProperty("game_id") long gameId,
        @JsonProperty("name") String name,
        @JsonProperty("bytes") long bytes,
        @JsonProperty("items") int items
) {
}
