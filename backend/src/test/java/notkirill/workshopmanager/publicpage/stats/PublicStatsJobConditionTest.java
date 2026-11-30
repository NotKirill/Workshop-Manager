package notkirill.workshopmanager.publicpage.stats;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PublicStatsJobConditionTest {
    private static boolean matches(MockEnvironment environment) {
        ConditionContext context = mock(ConditionContext.class);
        when(context.getEnvironment()).thenReturn(environment);
        return new PublicStatsJobCondition().matches(context, mock(AnnotatedTypeMetadata.class));
    }

    @Test
    void runsByDefault() {
        assertThat(matches(new MockEnvironment())).isTrue();
    }

    @Test
    void offWithThePublicPage() {
        assertThat(matches(new MockEnvironment().withProperty("application.public-page.enabled", "false"))).isFalse();
    }

    @Test
    void offWithTheStats() {
        assertThat(matches(new MockEnvironment().withProperty("application.public-page.stats.enabled", "false")))
                .isFalse();
    }
}
