package notkirill.workshopmanager.publicpage;

import notkirill.workshopmanager.security.auth.registration.RegistrationProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final RegistrationProperties registrationProperties;

    @Autowired
    public PublicController(RegistrationProperties registrationProperties) {
        this.registrationProperties = registrationProperties;
    }

    // Not cached by browsers: it only reads settings, and a changed setting should show at once
    @GetMapping("/info")
    public PublicInfoResponse info() {
        return new PublicInfoResponse(registrationProperties.mode());
    }
}
