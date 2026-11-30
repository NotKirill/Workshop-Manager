package notkirill.workshopmanager.item;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;
import org.springframework.validation.annotation.Validated;


@ConfigurationProperties("application.items")
@Validated
public record ItemProperties(
        @Name("max-dependency-depth") Integer maxDependencyDepth,
        @Name("max-dependency-items") Integer maxDependencyItems,
        @Name("daily-registration-limit") Integer dailyRegistrationLimit
) {
    public ItemProperties {
        if (maxDependencyDepth == null || maxDependencyDepth < 1) {
            maxDependencyDepth = 3;
        }
        if (maxDependencyItems == null || maxDependencyItems < 1) {
            maxDependencyItems = 500;
        }
        if (dailyRegistrationLimit == null || dailyRegistrationLimit < 1) {
            dailyRegistrationLimit = 2000;
        }
    }
}
