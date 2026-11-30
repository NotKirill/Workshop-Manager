package notkirill.workshopmanager.security.auth.registration;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SteamRegistrationRequest(
        @JsonProperty("ott") @NotBlank String ott,
        @JsonProperty("name") @NotBlank @Size(max = 50) String name,
        @JsonProperty("accept_privacy") @AssertTrue boolean acceptPrivacy
) {
    public SteamRegistrationRequest {
        name = name == null ? null : name.strip();
    }
}
