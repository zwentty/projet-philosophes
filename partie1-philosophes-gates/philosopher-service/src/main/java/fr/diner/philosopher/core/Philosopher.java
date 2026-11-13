package fr.diner.philosopher.core;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.random.RandomGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.diner.philosopher.clock.LogicalClock;
import fr.diner.philosopher.config.PhilosopherProperties;
import fr.diner.philosopher.model.EventType;
import fr.diner.philosopher.model.PhilosopherEvent;
import fr.diner.philosopher.model.PhilosopherState;
import fr.diner.philosopher.model.PhilosopherStatus;

/**
 * Philosophe "gâté" (partie 1) : il ne partage aucune ressource, il peut donc
 * manger dès qu'il a faim, en même temps que les autres.
 *
 * <pre>
 *   Penser --(HUNGRY)--> Avoir faim --(EATING)--> Manger --(DONE)--> Penser
 * </pre>
 *
 * Chaque transition produit un événement estampillé par l'horloge logique locale
 * puis envoyé au moniteur. Un échec d'envoi n'interrompt jamais le cycle de vie :
 * le moniteur détectera le trou dans la séquence des estampilles.
 */
public class Philosopher {

    private static final Logger log = LoggerFactory.getLogger(Philosopher.class);

    private final PhilosopherProperties props;
    private final LogicalClock clock;
    private final EventPublisher publisher;
    private final Sleeper sleeper;
    private final RandomGenerator random;
    private final Clock wallClock;
    private final long incarnation;

    private final AtomicReference<PhilosopherState> state = new AtomicReference<>(PhilosopherState.THINKING);
    private final AtomicLong mealsEaten = new AtomicLong();
    private final AtomicLong publishFailures = new AtomicLong();

    public Philosopher(PhilosopherProperties props,
                       LogicalClock clock,
                       EventPublisher publisher,
                       Sleeper sleeper,
                       RandomGenerator random,
                       Clock wallClock,
                       long incarnation) {
        this.props = props;
        this.clock = clock;
        this.publisher = publisher;
        this.sleeper = sleeper;
        this.random = random;
        this.wallClock = wallClock;
        this.incarnation = incarnation;
    }

    /** Exécute un cycle complet Penser -> Avoir faim -> Manger -> Penser. */
    public void runOneCycle() throws InterruptedException {
        // 1. Penser
        state.set(PhilosopherState.THINKING);
        sleeper.sleep(props.think().pick(random));

        // 2. Avoir faim
        long meal = mealsEaten.get() + 1;
        state.set(PhilosopherState.HUNGRY);
        emit(EventType.HUNGRY, meal);
        sleeper.sleep(props.hungry().pick(random));

        // 3. Manger (aucune fourchette à acquérir dans cette version)
        state.set(PhilosopherState.EATING);
        emit(EventType.EATING, meal);
        Duration eating = props.eat().pick(random);
        sleeper.sleep(eating);

        // 4. Reprendre la pensée
        mealsEaten.incrementAndGet();
        emit(EventType.DONE, meal);
        state.set(PhilosopherState.THINKING);
    }

    private void emit(EventType type, long meal) {
        long timestamp = clock.tick();
        PhilosopherEvent event = new PhilosopherEvent(
                props.id(), props.name(), incarnation, type, timestamp, meal, wallClock.instant());
        log.info("[{}] H={} {} (repas #{})", props.name(), timestamp, type, meal);
        try {
            publisher.publish(event);
        } catch (RuntimeException e) {
            publishFailures.incrementAndGet();
            log.warn("[{}] Échec d'envoi de {} (H={}) au moniteur : {}",
                    props.name(), type, timestamp, e.getMessage());
        }
    }

    public PhilosopherStatus status(boolean running) {
        return new PhilosopherStatus(props.id(), props.name(), incarnation, state.get(),
                mealsEaten.get(), clock.current(), publishFailures.get(), running);
    }

    public PhilosopherState state() {
        return state.get();
    }

    public long mealsEaten() {
        return mealsEaten.get();
    }

    public long publishFailures() {
        return publishFailures.get();
    }
}
