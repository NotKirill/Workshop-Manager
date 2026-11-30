package notkirill.workshopmanager.publicpage.stats;

import notkirill.workshopmanager.publicpage.PublicPageProperties;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class PublicStatsJobCondition implements Condition {
    @Override
    public boolean matches(@NonNull ConditionContext context, @NonNull AnnotatedTypeMetadata metadata) {
        return Binder.get(context.getEnvironment())
                .bind(PublicPageProperties.CONF_PATH, PublicPageProperties.class)
                .map(PublicPageProperties::statsEnabled)
                .orElse(true);
    }
}
