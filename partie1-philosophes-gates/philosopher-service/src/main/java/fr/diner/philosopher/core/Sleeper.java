package fr.diner.philosopher.core;

import java.time.Duration;

/**
 * Abstraction de l'attente. En production : {@code Thread.sleep}.
 * En test : une implémentation qui n'attend pas et enregistre les durées demandées.
 */
@FunctionalInterface
public interface Sleeper {

    void sleep(Duration duration) throws InterruptedException;

    static Sleeper real() {
        return duration -> Thread.sleep(duration.toMillis());
    }
}
