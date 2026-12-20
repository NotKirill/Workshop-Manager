package notkirill.workshopmanager.security.auth.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import notkirill.workshopmanager.security.auth.AuthService;
import notkirill.workshopmanager.security.auth.refresh.ClientInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final ClientInfoService clientInfoService;

    @Autowired
    public AuthController(AuthService authService, ClientInfoService clientInfoService) {
        this.authService = authService;
        this.clientInfoService = clientInfoService;
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid AuthRequest authRequest, HttpServletRequest servletRequest) {
        return authService.authenticateByAuthRequest(authRequest, clientInfoService.getClientInfo(servletRequest));
    }

    @PostMapping("/login-success")
    public AuthResponse loginSuccess(@RequestBody @Valid AuthSuccessRequest request,
                                     HttpServletRequest servletRequest) {
        return authService.authenticateBySignInToken(request.ott(), clientInfoService.getClientInfo(servletRequest));
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@RequestBody @Valid RefreshRequest request, HttpServletRequest servletRequest) {
        return authService.refresh(request, clientInfoService.getClientInfo(servletRequest));
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody @Valid PasswordChangeRequest request, HttpServletRequest servletRequest) {
        authService.changePasswordBySignIn(request, clientInfoService.getClientInfo(servletRequest));
    }

    @PostMapping("/logout")
    public void logout(@RequestBody @Valid LogoutRequest request) {
        authService.logout(request);
    }
}
