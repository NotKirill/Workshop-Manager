package notkirill.workshopmanager.security.auth.jwt;

import jakarta.annotation.Nullable;

import java.time.Instant;
import java.util.Date;

public record JwtPayload(
        String sub,
        Date iat,
        Date exp,
        @Nullable Instant authTime
) {
}
