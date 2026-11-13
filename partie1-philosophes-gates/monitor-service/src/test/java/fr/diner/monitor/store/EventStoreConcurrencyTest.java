package fr.diner.monitor.store;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.RepeatedTest;

import fr.diner.monitor.config.MonitorProperties;
import fr.diner.monitor.model.EventType;
import fr.diner.monitor.model.PhilosopherEvent;
import fr.diner.monitor.model.PhilosopherSnapshot;
import fr.diner.monitor.model.ReceivedEvent;

/**
 * Plusieurs threads (comme les threads Tomcat) enregistrent en parallèle des événements
 * mélangés et dupliqués : aucun ne doit être perdu, et l'historique doit être parfaitement reconstruit.
 */
class EventStoreConcurrencyTest {

    @RepeatedTest(5)
    void aucunEvenementPerduSousConcurrence() throws Exception {
        int philosophers = 5;
        int eventsPerPhilosopher = 600;
        EventStore store = new EventStore(new MonitorProperties(10_000, 100, Duration.ofMinutes(1)), Clock.systemUTC());

        EventType[] cycle = {EventType.HUNGRY, EventType.EATING, EventType.DONE};
        List<PhilosopherEvent> all = new ArrayList<>();
        for (int id = 1; id <= philosophers; id++) {
            for (int h = 1; h <= eventsPerPhilosopher; h++) {
                PhilosopherEvent e = new PhilosopherEvent(id, "P" + id, 1L, cycle[(h - 1) % 3], h, (h + 2) / 3, Instant.now());
                all.add(e);
                if (h % 10 == 0) {
                    all.add(e); // doublon (retransmission)
                }
            }
        }
        Collections.shuffle(all, new Random());

        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        int chunk = (all.size() + threads - 1) / threads;
        for (int t = 0; t < threads; t++) {
            List<PhilosopherEvent> part = all.subList(Math.min(all.size(), t * chunk), Math.min(all.size(), (t + 1) * chunk));
            pool.submit(() -> {
                go.await();
                part.forEach(store::record);
                return null;
            });
        }
        go.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        assertThat(store.stats().totalEvents()).isEqualTo((long) philosophers * eventsPerPhilosopher);
        for (int id = 1; id <= philosophers; id++) {
            PhilosopherSnapshot s = store.snapshot(id).orElseThrow();
            assertThat(s.received()).isEqualTo(eventsPerPhilosopher);
            assertThat(s.missing()).isZero();
            assertThat(s.duplicates()).isEqualTo(eventsPerPhilosopher / 10);
            assertThat(s.anomalies()).isEmpty();
            assertThat(s.mealsCompleted()).isEqualTo(eventsPerPhilosopher / 3);

            List<ReceivedEvent> history = store.history(id, 10_000).orElseThrow();
            for (int i = 0; i < history.size(); i++) {
                assertThat(history.get(i).event().logicalClock()).isEqualTo(i + 1);
            }
        }
    }
}
