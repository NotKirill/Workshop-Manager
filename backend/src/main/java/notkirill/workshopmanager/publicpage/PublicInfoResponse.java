package notkirill.workshopmanager.publicpage;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nullable;
import notkirill.workshopmanager.security.auth.registration.RegistrationMode;

public record PublicInfoResponse(
        @JsonProperty("public_page") boolean publicPage,
        @JsonProperty("stats") boolean stats,
        @JsonProperty("registration") RegistrationMode registration,
        @JsonProperty("contact") @Nullable String contact
) {
}
