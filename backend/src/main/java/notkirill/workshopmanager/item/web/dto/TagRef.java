package notkirill.workshopmanager.item.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import notkirill.workshopmanager.item.organization.tag.TagColor;

public record TagRef(
        @JsonProperty("id") long id,
        @JsonProperty("name") String name,
        @JsonProperty("color") TagColor color
) {
}
