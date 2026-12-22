package notkirill.workshopmanager.security.auth.registration;

import com.fasterxml.jackson.annotation.JsonTypeName;
import jakarta.annotation.Nullable;
import notkirill.workshopmanager.ott.TokenPayload;

@JsonTypeName("STEAM_SIGNUP")
public record SteamSignupPayload(String steamId, @Nullable String name) implements TokenPayload {
    @Override
    public String getType() {
        return "STEAM_SIGNUP";
    }
}
