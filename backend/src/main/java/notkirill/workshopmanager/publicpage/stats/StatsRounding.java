package notkirill.workshopmanager.publicpage.stats;

import jakarta.annotation.Nullable;

final class StatsRounding {
    static final long HIDDEN_BELOW = 10;

    private StatsRounding() {
    }

    // 7 → null, 37 → 30, 1234 → 1200, 98765 → 98000
    static @Nullable Long roundDown(long value) {
        if (value < HIDDEN_BELOW) {
            return null;
        }
        long step = 1;
        while (value / step >= 100) {
            step *= 10;
        }
        return value / step * step;
    }
}
