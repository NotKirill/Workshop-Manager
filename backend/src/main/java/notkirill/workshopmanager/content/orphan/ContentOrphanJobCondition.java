package notkirill.workshopmanager.content.orphan;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class ContentOrphanJobCondition implements Condition {
    @Override
    public boolean matches(@NonNull ConditionContext context, @NonNull AnnotatedTypeMetadata metadata) {
        return Binder.get(context.getEnvironment())
                .bind(ContentOrphanProperties.CONF_PATH, ContentOrphanProperties.class)
                .map(ContentOrphanProperties::enabled)
                .orElse(true);
    }
}
