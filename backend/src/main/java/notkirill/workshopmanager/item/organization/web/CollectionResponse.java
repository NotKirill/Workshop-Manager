package notkirill.workshopmanager.item.organization.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import notkirill.workshopmanager.item.organization.tag.TagColor;

public record CollectionResponse(
        @JsonProperty("id") long id,
        @JsonProperty("name") String name,
        @JsonProperty("game_id") long gameId,
        @JsonProperty("item_count") long itemCount,
        @JsonProperty("color") TagColor color
) {
}
