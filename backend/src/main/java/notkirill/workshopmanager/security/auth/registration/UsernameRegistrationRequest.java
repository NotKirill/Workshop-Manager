package notkirill.workshopmanager.security.auth.registration;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsernameRegistrationRequest(
        @JsonProperty("username") @NotBlank @Size(max = 50) String username,
        @JsonProperty("password") @NotBlank @Size(max = 128) String password,
        @JsonProperty("accept_privacy") @AssertTrue boolean acceptPrivacy
) {
}
