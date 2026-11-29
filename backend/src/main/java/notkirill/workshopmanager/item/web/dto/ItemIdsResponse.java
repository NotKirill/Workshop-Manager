package notkirill.workshopmanager.item.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ItemIdsResponse(
        @JsonProperty("ids") List<Long> ids,
        @JsonProperty("total") long total
) {
}
