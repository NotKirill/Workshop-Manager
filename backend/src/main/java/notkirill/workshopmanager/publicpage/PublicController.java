package notkirill.workshopmanager.publicpage;

import notkirill.workshopmanager.exception.NotFoundException;
import notkirill.workshopmanager.publicpage.stats.PublicStats;
import notkirill.workshopmanager.publicpage.stats.PublicStatsService;
import notkirill.workshopmanager.security.auth.registration.RegistrationProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final PublicPageProperties pageProperties;
    private final RegistrationProperties registrationProperties;
    private final PublicStatsService statsService;

    @Autowired
    public PublicController(PublicPageProperties pageProperties, RegistrationProperties registrationProperties,
                            PublicStatsService statsService) {
        this.pageProperties = pageProperties;
        this.registrationProperties = registrationProperties;
        this.statsService = statsService;
    }

    @GetMapping("/info")
    public PublicInfoResponse info() {
        return new PublicInfoResponse(
                pageProperties.enabled(), pageProperties.statsEnabled(),
                registrationProperties.mode(), pageProperties.contact()
        );
    }

    @GetMapping("/stats")
    public ResponseEntity<PublicStats> stats() {
        if (!pageProperties.statsEnabled()) {
            throw new NotFoundException("STATS_DISABLED", "Public statistics are turned off");
        }
        return statsService.find()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
