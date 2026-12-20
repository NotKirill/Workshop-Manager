package notkirill.workshopmanager.security.auth.limit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.time.Duration;

@ConfigurationProperties("application.security.sign-in-failures")
public record SignInLimitProperties(
        @Name("max") Integer max,
        @Name("window") Duration window
) {
    public SignInLimitProperties {
        if (max == null || max < 1) {
            max = 20;
        }
        if (window == null || window.isNegative() || window.isZero()) {
            window = Duration.ofHours(1);
        }
    }
}
