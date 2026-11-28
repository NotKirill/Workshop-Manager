package notkirill.workshopmanager.content.orphan;

import notkirill.workshopmanager.scheduler.ValidQuartzCron;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(ContentOrphanProperties.CONF_PATH)
@Validated
public record ContentOrphanProperties(
        @Name("enabled") Boolean enabled,
        @Name("cron") @ValidQuartzCron String cron,
        @Name("grace-period") Duration gracePeriod,
        @Name("batch-size") Integer batchSize
) {
    public static final String CONF_PATH = "application.content.orphans";

    public ContentOrphanProperties {
        if (enabled == null) {
            enabled = true;
        }
        if (cron == null || cron.isBlank()) {
            cron = "0 45 * * * ? *";
        }
        if (gracePeriod == null) {
            gracePeriod = Duration.ofDays(7);
        }
        if (batchSize == null || batchSize <= 0) {
            batchSize = 50;
        }
    }
}
