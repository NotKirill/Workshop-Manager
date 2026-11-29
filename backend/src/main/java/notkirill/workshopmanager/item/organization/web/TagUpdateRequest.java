package notkirill.workshopmanager.item.organization.web;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import notkirill.workshopmanager.item.organization.tag.TagColor;

public record TagUpdateRequest(
        @JsonProperty("name") @Size(max = 100) String name,
        @JsonProperty("color") TagColor color
) {
    @JsonIgnore
    @AssertTrue
    public boolean isNameNotBlank() {
        return name == null || !name.isBlank();
    }

    @JsonIgnore
    @AssertTrue
    public boolean isAnythingGiven() {
        return name != null || color != null;
    }
}
