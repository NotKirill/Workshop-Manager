package notkirill.workshopmanager.publicpage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import notkirill.workshopmanager.common.Texts;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(PublicPageProperties.CONF_PATH)
@Validated
public record PublicPageProperties(
        @Name("enabled") Boolean enabled,
        @Name("contact") @Size(max = 200) String contact,
        @Name("stats") @Valid Stats stats
) {
    public static final String CONF_PATH = "application.public-page";

    public PublicPageProperties {
        if (enabled == null) {
            enabled = true;
        }
        contact = Texts.blankToNull(contact);
        if (stats == null) {
            stats = new Stats(null, null);
        }
    }

    public boolean statsEnabled() {
        return enabled && stats.enabled();
    }

    public record Stats(
            @Name("enabled") Boolean enabled,
            @Name("interval") Duration interval
    ) {
        public Stats {
            if (enabled == null) {
                enabled = true;
            }
            if (interval == null) {
                interval = Duration.ofHours(1);
            }
        }
    }
}
