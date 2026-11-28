package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;
import notkirill.workshopmanager.modspace.ModspaceType;

public record ItemStorageResponse(
        @JsonProperty("internal_id") long internalId,
        @JsonProperty("modspace") ModspaceType modspace,
        @JsonProperty("original_id") String originalId,
        @JsonProperty("title") String title,
        @JsonProperty("game_id") long gameId,
        @JsonProperty("game_name") String gameName,
        @JsonProperty("bytes") long bytes,
        @JsonProperty("revisions") long revisions,
        @JsonProperty("users") long users,
        @JsonProperty("keepers") long keepers
) {
}
