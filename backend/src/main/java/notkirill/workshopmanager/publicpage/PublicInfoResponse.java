package notkirill.workshopmanager.publicpage;

import com.fasterxml.jackson.annotation.JsonProperty;
import notkirill.workshopmanager.security.auth.registration.RegistrationMode;

public record PublicInfoResponse(
        @JsonProperty("registration") RegistrationMode registration
) {
}
