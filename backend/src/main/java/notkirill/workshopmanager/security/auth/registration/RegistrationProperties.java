package notkirill.workshopmanager.security.auth.registration;

import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Set;

@ConfigurationProperties(RegistrationProperties.CONF_PATH)
@Validated
public record RegistrationProperties(
        @Name("mode") RegistrationMode mode,
        @Name("permissions") Set<PermissionEnum> permissions,
        @Name("quota") DataSize quota,
        @Name("steam-signup-ttl") Duration steamSignupTtl,
        @Name("max-per-hour") Integer maxPerHour,
        @Name("max-pending") Integer maxPending
) {
    public static final String CONF_PATH = "application.registration";

    public RegistrationProperties {
        if (mode == null) {
            mode = RegistrationMode.APPROVAL;
        }
        permissions = permissions == null ? PermissionEnum.DEFAULT_USER : Set.copyOf(permissions);
        if (steamSignupTtl == null) {
            steamSignupTtl = Duration.ofMinutes(15);
        }
        if (maxPerHour == null || maxPerHour < 1) {
            maxPerHour = 20;
        }
        if (maxPending == null || maxPending < 1) {
            maxPending = 50;
        }
    }

    public boolean isOpen() {
        return mode != RegistrationMode.CLOSED;
    }
}
