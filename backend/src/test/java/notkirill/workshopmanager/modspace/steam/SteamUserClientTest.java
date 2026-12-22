package notkirill.workshopmanager.modspace.steam;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SteamUserClientTest {
    private static final String BASE_URL = "https://steam.test";
    private static final String STEAM_ID = "76561197960287930";

    private RestClient.Builder webApi;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        webApi = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(webApi).build();
    }

    @Test
    void playerNameComesFromTheProfile() {
        steamAnswers("{\"steamid\": \"" + STEAM_ID + "\", \"personaname\": \"Rabscuttle\"}");

        assertThat(client("key").findPlayerName(STEAM_ID)).contains("Rabscuttle");
    }

    @Test
    void blankPlayerNameIsNoName() {
        steamAnswers("{\"steamid\": \"" + STEAM_ID + "\", \"personaname\": \"  \"}");

        assertThat(client("key").findPlayerName(STEAM_ID)).isEmpty();
    }

    @Test
    void unknownAccountHasNoName() {
        steamAnswers("");

        assertThat(client("key").findPlayerName(STEAM_ID)).isEmpty();
    }

    @Test
    void steamFailureIsNoName() {
        server.expect(requestTo(startsWith(BASE_URL))).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThat(client("key").findPlayerName(STEAM_ID)).isEmpty();
    }

    @Test
    void withoutAKeySteamIsNotAsked() {
        assertThat(client(null).findPlayerName(STEAM_ID)).isEmpty();
    }

    private SteamUserClient client(String webApiKey) {
        return new SteamUserClient(new SteamProperties(webApiKey, null, null, null), webApi.build());
    }

    private void steamAnswers(String players) {
        server.expect(requestTo(startsWith(BASE_URL + "/ISteamUser/GetPlayerSummaries/v2/")))
                .andRespond(withSuccess(
                        "{\"response\": {\"players\": [" + players + "]}}", MediaType.APPLICATION_JSON));
    }
}
