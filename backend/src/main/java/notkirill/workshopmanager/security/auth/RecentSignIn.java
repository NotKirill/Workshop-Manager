package notkirill.workshopmanager.security.auth;

import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.security.auth.jwt.JwtAuthentication;
import notkirill.workshopmanager.security.auth.jwt.JwtProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
public class RecentSignIn {
    private final JwtProperties properties;
    private final Clock clock;

    @Autowired
    public RecentSignIn(JwtProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Instant authTime = authentication instanceof JwtAuthentication jwt ? jwt.getAuthTime() : null;
        if (authTime == null || authTime.isBefore(Instant.now(clock).minus(properties.recentSignIn()))) {
            throw new ForbiddenException("REAUTHENTICATION_REQUIRED", "Sign in again to change this");
        }
    }
}
