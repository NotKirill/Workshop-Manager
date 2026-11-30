package notkirill.workshopmanager.security.auth.provider.steam;

import notkirill.workshopmanager.FrontendProperties;
import notkirill.workshopmanager.exception.ExternalServiceException;
import notkirill.workshopmanager.exception.ServiceUnavailableException;
import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import notkirill.workshopmanager.security.auth.registration.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SteamWebServiceTest {
    private static final String STEAM_ID = "76561198000000001";
    private static final String STATE = "state-0123456789abcdef";

    private SteamOpenIdService service;
    private RegistrationService registrationService;
    private SteamWebService webService;

    private static void assertRedirect(String url, String path, String token) {
        UriComponents redirect = UriComponentsBuilder.fromUriString(url).build();
        assertThat(redirect.getHost()).isEqualTo("wm.example");
        assertThat(redirect.getPath()).isEqualTo(path);
        assertThat(redirect.getQueryParams().toSingleValueMap()).isEqualTo(Map.of("ott", token, "state", STATE));
    }

    private static LinkedMultiValueMap<String, String> callback() {
        LinkedMultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("state", STATE);
        return params;
    }

    @BeforeEach
    void setUp() {
        service = mock(SteamOpenIdService.class);
        registrationService = mock(RegistrationService.class);
        webService = new SteamWebService(
                service, registrationService,
                new FrontendProperties(URI.create("https://wm.example"))
        );
    }

    @Test
    void knownAccountSignsIn() {
        when(service.verifyLogin(any())).thenReturn(STEAM_ID);
        when(registrationService.canSignUpBySteam(STEAM_ID)).thenReturn(false);
        when(service.issueSignInToken(STEAM_ID)).thenReturn("sign-in-token");

        assertRedirect(webService.finishLogin(callback()), "/login-success", "sign-in-token");
    }

    @Test
    void unknownAccountGoesToSignUpWhileRegistrationIsOpen() {
        when(service.verifyLogin(any())).thenReturn(STEAM_ID);
        when(registrationService.canSignUpBySteam(STEAM_ID)).thenReturn(true);
        when(registrationService.issueSteamSignupToken(STEAM_ID)).thenReturn("sign-up-token");

        assertRedirect(webService.finishLogin(callback()), "/register/steam", "sign-up-token");
        verify(service, never()).issueSignInToken(any());
    }

    @Test
    void refusedOrTransientFailuresAskToTryAgainLater() {
        for (RuntimeException e : new RuntimeException[]{
                new RateLimitExceededException("THIRD_PARTY_RATE_LIMIT", "quota used up"),
                new ServiceUnavailableException("THIRD_PARTY_UNAVAILABLE", "circuit open"),
                new ExternalServiceException("STEAM_OPENID_ERROR", "HTTP 503", true)}) {
            doThrow(e).when(service).verifyLogin(any());

            assertThat(loginRedirect()).isEqualTo("https://wm.example/login?error=steam_unavailable");
        }
    }

    @Test
    void rejectedAssertionFails() {
        when(service.verifyLogin(any())).thenThrow(
                new IllegalArgumentException("Steam rejected OpenID assertion"));

        assertThat(loginRedirect()).isEqualTo("https://wm.example/login?error=steam_failed");
    }

    @Test
    void permanentSteamErrorFails() {
        when(service.verifyLogin(any()))
                .thenThrow(new ExternalServiceException("STEAM_OPENID_ERROR", "HTTP 400", false));

        assertThat(loginRedirect()).isEqualTo("https://wm.example/login?error=steam_failed");
    }

    private String loginRedirect() {
        return webService.finishLogin(new LinkedMultiValueMap<>());
    }
}
