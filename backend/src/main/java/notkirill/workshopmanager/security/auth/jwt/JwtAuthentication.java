package notkirill.workshopmanager.security.auth.jwt;

import jakarta.annotation.Nullable;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;

public final class JwtAuthentication extends AbstractAuthenticationToken {
    private final UserDetails user;
    @Nullable
    private final Instant authTime;

    public JwtAuthentication(UserDetails user, @Nullable Instant authTime) {
        super(user.getAuthorities());
        this.user = user;
        this.authTime = authTime;
        super.setAuthenticated(true);
    }

    @Override
    public UserDetails getPrincipal() {
        return user;
    }

    @Override
    public @Nullable Object getCredentials() {
        return null;
    }

    public @Nullable Instant getAuthTime() {
        return authTime;
    }
}
