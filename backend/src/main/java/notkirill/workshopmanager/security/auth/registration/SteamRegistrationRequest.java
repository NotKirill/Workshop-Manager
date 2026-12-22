package notkirill.workshopmanager.security.auth.registration;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import notkirill.workshopmanager.common.Texts;

public record SteamRegistrationRequest(
        @JsonProperty("ott") @NotBlank String ott,
        @JsonProperty("name") @Nullable @Size(max = 50) String name,
        @JsonProperty("accept_privacy") @AssertTrue boolean acceptPrivacy
) {
    public SteamRegistrationRequest {
        name = Texts.blankToNull(name);
    }
}
