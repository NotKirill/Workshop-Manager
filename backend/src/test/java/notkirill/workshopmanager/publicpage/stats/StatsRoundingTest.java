package notkirill.workshopmanager.publicpage.stats;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatsRoundingTest {
    @Test
    void smallNumbersAreHidden() {
        assertThat(StatsRounding.roundDown(0)).isNull();
        assertThat(StatsRounding.roundDown(9)).isNull();
    }

    @Test
    void numbersKeepTwoSignificantDigitsRoundedDown() {
        assertThat(StatsRounding.roundDown(10)).isEqualTo(10);
        assertThat(StatsRounding.roundDown(37)).isEqualTo(37);
        assertThat(StatsRounding.roundDown(99)).isEqualTo(99);
        assertThat(StatsRounding.roundDown(100)).isEqualTo(100);
        assertThat(StatsRounding.roundDown(1234)).isEqualTo(1200);
        assertThat(StatsRounding.roundDown(98765)).isEqualTo(98000);
        assertThat(StatsRounding.roundDown(1_234_567_890L)).isEqualTo(1_200_000_000L);
        assertThat(StatsRounding.roundDown(Long.MAX_VALUE)).isEqualTo(9_200_000_000_000_000_000L);
    }
}
