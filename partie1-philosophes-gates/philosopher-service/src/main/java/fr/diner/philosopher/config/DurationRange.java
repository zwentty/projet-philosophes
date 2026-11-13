package fr.diner.philosopher.config;

import java.time.Duration;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** Intervalle [min, max] dans lequel on tire une durée aléatoire (uniforme, à la milliseconde). */
public record DurationRange(Duration min, Duration max) {

    public DurationRange {
        Objects.requireNonNull(min, "min est obligatoire");
        Objects.requireNonNull(max, "max est obligatoire");
        if (min.isNegative()) {
            throw new IllegalArgumentException("min doit être positif ou nul : " + min);
        }
        if (max.compareTo(min) < 0) {
            throw new IllegalArgumentException("max (" + max + ") doit être >= min (" + min + ")");
        }
    }

    public static DurationRange ofMillis(long min, long max) {
        return new DurationRange(Duration.ofMillis(min), Duration.ofMillis(max));
    }

    /** Tire une durée uniformément dans [min, max]. */
    public Duration pick(RandomGenerator random) {
        long lo = min.toMillis();
        long hi = max.toMillis();
        return lo == hi ? Duration.ofMillis(lo) : Duration.ofMillis(random.nextLong(lo, hi + 1));
    }
}
