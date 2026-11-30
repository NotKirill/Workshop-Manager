package notkirill.workshopmanager.security.auth.registration;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nullable;
import notkirill.workshopmanager.security.auth.web.AuthResponse;

public record RegistrationResponse(
        @JsonProperty("status") Status status,
        @JsonProperty("access_token") @Nullable String accessToken,
        @JsonProperty("refresh_token") @Nullable String refreshToken
) {
    public static RegistrationResponse pending() {
        return new RegistrationResponse(Status.PENDING, null, null);
    }

    public static RegistrationResponse active(AuthResponse tokens) {
        return new RegistrationResponse(Status.ACTIVE, tokens.accessToken(), tokens.refreshToken());
    }

    public enum Status {
        ACTIVE, PENDING
    }
}
