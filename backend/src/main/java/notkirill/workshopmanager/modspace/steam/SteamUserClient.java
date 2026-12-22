package notkirill.workshopmanager.modspace.steam;

import notkirill.workshopmanager.common.RandomBatches;
import notkirill.workshopmanager.common.Texts;
import notkirill.workshopmanager.exception.ApiException;
import notkirill.workshopmanager.ratelimit.ApiClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static notkirill.workshopmanager.modspace.steam.SteamJsonUtil.getJson;
import static notkirill.workshopmanager.modspace.steam.SteamJsonUtil.text;

@Component
public class SteamUserClient {
    private static final Logger log = LoggerFactory.getLogger(SteamUserClient.class);

    private final SteamProperties properties;
    private final RestClient webApi;

    @Autowired
    public SteamUserClient(SteamProperties properties,
                           @Qualifier(ApiClientConfig.STEAM_WEB_API_CLIENT) RestClient webApi) {
        this.properties = properties;
        this.webApi = webApi;
    }

    public boolean supportsPlayerSummaries() {
        return properties.hasWebApiKey();
    }

    public Map<String, SteamPlayerSummary> getPlayerSummaries(Collection<String> steamIds) {
        if (!properties.hasWebApiKey() || steamIds.isEmpty()) {
            return Map.of();
        }
        Map<String, SteamPlayerSummary> result = new HashMap<>();
        List<String> ids = new ArrayList<>(new LinkedHashSet<>(steamIds));
        for (List<String> batch : batches(ids)) {
            JsonNode root = getJson(
                    webApi, uri -> uri
                            .path("/ISteamUser/GetPlayerSummaries/v2/")
                            .queryParam("key", properties.webApiKey())
                            .queryParam("steamids", String.join(",", batch))
                            .build(), "GetPlayerSummaries"
            );
            for (JsonNode player : root.path("response").path("players")) {
                String steamId = text(player, "steamid");
                if (steamId != null) {
                    result.put(
                            steamId, new SteamPlayerSummary(
                                    steamId, text(player, "personaname"),
                                    text(player, "profileurl"), text(player, "avatarfull")
                            )
                    );
                }
            }
        }
        return result;
    }

    public Optional<String> findPlayerName(String steamId) {
        try {
            return Optional.ofNullable(getPlayerSummaries(List.of(steamId)).get(steamId))
                    .map(SteamPlayerSummary::personaName)
                    .map(Texts::blankToNull);
        } catch (ApiException e) {
            log.warn("Steam name could not be read: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private List<List<String>> batches(List<String> ids) {
        return RandomBatches.split(
                ids, properties.batchMinSize(), properties.batchMaxSize(),
                ThreadLocalRandom.current()
        );
    }
}
