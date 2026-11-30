package notkirill.workshopmanager.user.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record DeleteAccountRequest(
        @JsonProperty("password") @Size(max = 128) String password
) {
}
