package notkirill.workshopmanager.security.auth.registration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/register")
public class RegistrationController {
    private final RegistrationService registrationService;

    @Autowired
    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@RequestBody @Valid UsernameRegistrationRequest request,
                                         HttpServletRequest servletRequest) {
        return registrationService.registerByUsername(request, servletRequest);
    }

    @PostMapping("/steam")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse registerBySteam(@RequestBody @Valid SteamRegistrationRequest request,
                                                HttpServletRequest servletRequest) {
        return registrationService.registerBySteam(request, servletRequest);
    }
}
