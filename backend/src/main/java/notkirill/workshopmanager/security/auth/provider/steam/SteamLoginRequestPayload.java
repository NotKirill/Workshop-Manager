package notkirill.workshopmanager.security.auth.provider.steam;

import com.fasterxml.jackson.annotation.JsonTypeName;
import notkirill.workshopmanager.ott.TokenPayload;

@JsonTypeName("STEAM_LOGIN_REQUEST")
public record SteamLoginRequestPayload() implements TokenPayload {
    @Override
    public String getType() {
        return "STEAM_LOGIN_REQUEST";
    }
}
