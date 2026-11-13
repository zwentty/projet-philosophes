package fr.diner.philosopher.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Random;

import org.junit.jupiter.api.Test;

class DurationRangeTest {

    @Test
    void tireToujoursDansLIntervalle() {
        DurationRange range = DurationRange.ofMillis(100, 200);
        Random random = new Random(42);
        for (int i = 0; i < 10_000; i++) {
            assertThat(range.pick(random)).isBetween(Duration.ofMillis(100), Duration.ofMillis(200));
        }
    }

    @Test
    void intervalleReduitAUnPoint() {
        assertThat(DurationRange.ofMillis(50, 50).pick(new Random())).isEqualTo(Duration.ofMillis(50));
    }

    @Test
    void refuseUnIntervalleInvalide() {
        assertThatThrownBy(() -> DurationRange.ofMillis(200, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> DurationRange.ofMillis(-1, 100)).isInstanceOf(IllegalArgumentException.class);
    }
}
