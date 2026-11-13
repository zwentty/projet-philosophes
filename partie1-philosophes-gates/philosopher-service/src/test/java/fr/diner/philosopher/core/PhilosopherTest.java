package fr.diner.philosopher.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import fr.diner.philosopher.clock.LogicalClock;
import fr.diner.philosopher.config.DurationRange;
import fr.diner.philosopher.config.PhilosopherProperties;
import fr.diner.philosopher.model.EventType;
import fr.diner.philosopher.model.PhilosopherEvent;
import fr.diner.philosopher.model.PhilosopherState;

class PhilosopherTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    private EventPublisher publisher;
    private LogicalClock clock;
    private List<Duration> sleeps;
    private PhilosopherProperties props;

    @BeforeEach
    void setUp() {
        publisher = mock(EventPublisher.class);
        clock = new LogicalClock();
        sleeps = new ArrayList<>();
        props = new PhilosopherProperties(3, "Socrate", "http://monitor", null, false,
                DurationRange.ofMillis(100, 200),   // penser
                DurationRange.ofMillis(10, 20),     // avoir faim
                DurationRange.ofMillis(300, 400));  // manger
    }

    private Philosopher philosopher(Sleeper sleeper) {
        return new Philosopher(props, clock, publisher, sleeper, new Random(7),
                Clock.fixed(NOW, ZoneOffset.UTC), 999L);
    }

    @Test
    void unCycleEmetHungryEatingDoneAvecDesEstampillesCroissantes() throws Exception {
        philosopher(sleeps::add).runOneCycle();

        ArgumentCaptor<PhilosopherEvent> captor = ArgumentCaptor.forClass(PhilosopherEvent.class);
        verify(publisher, times(3)).publish(captor.capture());
        List<PhilosopherEvent> events = captor.getAllValues();

        assertThat(events).extracting(PhilosopherEvent::type)
                .containsExactly(EventType.HUNGRY, EventType.EATING, EventType.DONE);
        assertThat(events).extracting(PhilosopherEvent::logicalClock).containsExactly(1L, 2L, 3L);
        assertThat(events).allSatisfy(e -> {
            assertThat(e.philosopherId()).isEqualTo(3);
            assertThat(e.philosopherName()).isEqualTo("Socrate");
            assertThat(e.incarnation()).isEqualTo(999L);
            assertThat(e.mealNumber()).isEqualTo(1L);
            assertThat(e.physicalTime()).isEqualTo(NOW);
        });
    }

    @Test
    void lesDureesTireesRespectentLaConfiguration() throws Exception {
        philosopher(sleeps::add).runOneCycle();

        assertThat(sleeps).hasSize(3);
        assertThat(sleeps.get(0)).isBetween(Duration.ofMillis(100), Duration.ofMillis(200));
        assertThat(sleeps.get(1)).isBetween(Duration.ofMillis(10), Duration.ofMillis(20));
        assertThat(sleeps.get(2)).isBetween(Duration.ofMillis(300), Duration.ofMillis(400));
    }

    @Test
    void lEtatSuitLeCycleDeVie() throws Exception {
        // On observe l'état au moment de chaque attente : penser, avoir faim, manger.
        List<PhilosopherState> observed = new ArrayList<>();
        AtomicReference<Philosopher> ref = new AtomicReference<>();
        Philosopher p = philosopher(d -> observed.add(ref.get().state()));
        ref.set(p);

        p.runOneCycle();

        assertThat(observed).containsExactly(
                PhilosopherState.THINKING, PhilosopherState.HUNGRY, PhilosopherState.EATING);
        assertThat(p.state()).isEqualTo(PhilosopherState.THINKING);
        assertThat(p.mealsEaten()).isEqualTo(1);
    }

    @Test
    void plusieursCyclesIncrementLesRepasEtLHorloge() throws Exception {
        Philosopher p = philosopher(sleeps::add);
        for (int i = 0; i < 5; i++) {
            p.runOneCycle();
        }
        assertThat(p.mealsEaten()).isEqualTo(5);
        assertThat(clock.current()).isEqualTo(15);
        assertThat(p.status(false).logicalClock()).isEqualTo(15);
    }

    @Test
    void unMoniteurIndisponibleNInterromptPasLeCycle() throws Exception {
        doThrow(new IllegalStateException("moniteur injoignable")).when(publisher).publish(any());
        Philosopher p = philosopher(sleeps::add);

        p.runOneCycle();

        assertThat(p.mealsEaten()).isEqualTo(1);
        assertThat(p.publishFailures()).isEqualTo(3);
        // L'horloge avance quand même : le moniteur verra un trou dans la séquence.
        assertThat(clock.current()).isEqualTo(3);
    }

    @Test
    void uneInterruptionPendantLaReflexionNEmetAucunEvenement() {
        Philosopher p = philosopher(d -> { throw new InterruptedException(); });
        try {
            p.runOneCycle();
        } catch (InterruptedException expected) {
            // attendu
        }
        verify(publisher, times(0)).publish(any());
        assertThat(p.mealsEaten()).isZero();
    }
}
