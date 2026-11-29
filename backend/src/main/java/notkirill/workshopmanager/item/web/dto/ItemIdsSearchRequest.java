package notkirill.workshopmanager.item.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ItemIdsSearchRequest(
        @JsonProperty("search_query") String searchQuery
) {
}
