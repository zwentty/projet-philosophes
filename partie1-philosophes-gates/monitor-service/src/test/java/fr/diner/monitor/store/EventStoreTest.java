package fr.diner.monitor.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.diner.monitor.config.MonitorProperties;
import fr.diner.monitor.model.EventType;
import fr.diner.monitor.model.MonitorStats;
import fr.diner.monitor.model.PhilosopherEvent;
import fr.diner.monitor.model.PhilosopherSnapshot;
import fr.diner.monitor.model.PhilosopherState;
import fr.diner.monitor.model.ReceivedEvent;
import fr.diner.monitor.model.RecordResult;
import fr.diner.monitor.model.Timeline;

class EventStoreTest {

    private static final Instant T0 = Instant.parse("2026-01-01T12:00:00Z");

    /** Horloge contrôlable par le test. */
    static final class MutableClock extends Clock {
        Instant now = T0;

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private MutableClock clock;
    private EventStore store;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        store = new EventStore(new MonitorProperties(100, 50, Duration.ofSeconds(15)), clock);
    }

    private static PhilosopherEvent ev(int id, long incarnation, EventType type, long h, long meal) {
        return new PhilosopherEvent(id, "P" + id, incarnation, type, h, meal, T0.plusMillis(h * 100));
    }

    private static PhilosopherEvent ev(int id, EventType type, long h) {
        return ev(id, 1L, type, h, (h + 2) / 3);
    }

    @Test
    void reconstruitLHistoireDansLOrdreDeLHorlogeLogique() {
        // Arrivée dans le désordre : 2, 1, 3
        assertThat(store.record(ev(1, EventType.EATING, 2))).isEqualTo(RecordResult.ACCEPTED);
        assertThat(store.record(ev(1, EventType.HUNGRY, 1))).isEqualTo(RecordResult.ACCEPTED_LATE);
        assertThat(store.record(ev(1, EventType.DONE, 3))).isEqualTo(RecordResult.ACCEPTED);

        List<ReceivedEvent> history = store.history(1, 100).orElseThrow();
        assertThat(history).extracting(r -> r.event().logicalClock()).containsExactly(1L, 2L, 3L);
        assertThat(history).extracting(r -> r.event().type())
                .containsExactly(EventType.HUNGRY, EventType.EATING, EventType.DONE);
        assertThat(history).extracting(ReceivedEvent::arrivalSeq).containsExactly(2L, 1L, 3L);

        PhilosopherSnapshot s = store.snapshot(1).orElseThrow();
        assertThat(s.late()).isEqualTo(1);
        assertThat(s.missing()).isZero();
        assertThat(s.anomalies()).isEmpty();
        assertThat(s.state()).isEqualTo(PhilosopherState.THINKING);
        assertThat(s.mealsCompleted()).isEqualTo(1);
    }

    @Test
    void lEtatCourantEstCeluiDeLaPlusGrandeEstampilleEtPasDuDernierArrive() {
        store.record(ev(1, EventType.EATING, 2));
        store.record(ev(1, EventType.HUNGRY, 1)); // arrivé en dernier mais plus ancien
        assertThat(store.snapshot(1).orElseThrow().state()).isEqualTo(PhilosopherState.EATING);
    }

    @Test
    void ignoreLesDoublons() {
        store.record(ev(1, EventType.HUNGRY, 1));
        assertThat(store.record(ev(1, EventType.HUNGRY, 1))).isEqualTo(RecordResult.DUPLICATE);

        PhilosopherSnapshot s = store.snapshot(1).orElseThrow();
        assertThat(s.received()).isEqualTo(1);
        assertThat(s.duplicates()).isEqualTo(1);
        assertThat(store.stats().totalEvents()).isEqualTo(1);
    }

    @Test
    void detecteLesEvenementsManquants() {
        store.record(ev(1, EventType.HUNGRY, 1));
        store.record(ev(1, EventType.HUNGRY, 4)); // 2 et 3 perdus

        PhilosopherSnapshot s = store.snapshot(1).orElseThrow();
        assertThat(s.missing()).isEqualTo(2);
        assertThat(s.anomalies()).isEmpty(); // pas de jugement à travers un trou
    }

    @Test
    void moniteurDemarreEnRetardLesPremiersEvenementsSontComptesManquants() {
        store.record(ev(1, EventType.HUNGRY, 40));
        assertThat(store.snapshot(1).orElseThrow().missing()).isEqualTo(39);
    }

    @Test
    void signaleUneTransitionInvalideEntreDeuxEstampillesConsecutives() {
        store.record(ev(1, EventType.HUNGRY, 1));
        store.record(ev(1, EventType.DONE, 2)); // DONE sans EATING

        assertThat(store.snapshot(1).orElseThrow().anomalies())
                .singleElement().asString().contains("Transition invalide");
    }

    @Test
    void detecteUneTransitionInvalideMemeQuandLeTrouSeComble() {
        store.record(ev(1, EventType.HUNGRY, 1));
        store.record(ev(1, EventType.EATING, 3));
        store.record(ev(1, EventType.HUNGRY, 2)); // arrive en retard : HUNGRY->HUNGRY et HUNGRY->EATING
        assertThat(store.snapshot(1).orElseThrow().anomalies()).hasSize(1);
    }

    @Test
    void unRedemarrageRemetLHistoriqueAZeroEtIgnoreLAncienneIncarnation() {
        store.record(ev(1, 100L, EventType.HUNGRY, 1, 1));
        store.record(ev(1, 100L, EventType.EATING, 2, 1));

        assertThat(store.record(ev(1, 200L, EventType.HUNGRY, 1, 1))).isEqualTo(RecordResult.ACCEPTED);
        assertThat(store.record(ev(1, 100L, EventType.DONE, 3, 1))).isEqualTo(RecordResult.STALE);

        PhilosopherSnapshot s = store.snapshot(1).orElseThrow();
        assertThat(s.restarts()).isEqualTo(1);
        assertThat(s.incarnation()).isEqualTo(200L);
        assertThat(s.received()).isEqualTo(1);
        assertThat(s.state()).isEqualTo(PhilosopherState.HUNGRY);
    }

    @Test
    void lesPhilosophesPeuventMangerSimultanement() {
        for (int id = 1; id <= 5; id++) {
            store.record(ev(id, EventType.HUNGRY, 1));
            store.record(ev(id, EventType.EATING, 2));
        }
        MonitorStats stats = store.stats();
        assertThat(stats.philosophers()).isEqualTo(5);
        assertThat(stats.eatingNow()).isEqualTo(5);
        assertThat(stats.maxSimultaneousEaters()).isEqualTo(5);

        store.record(ev(3, EventType.DONE, 3));
        assertThat(store.stats().eatingNow()).isEqualTo(4);
        assertThat(store.stats().maxSimultaneousEaters()).isEqualTo(5);
    }

    @Test
    void unPhilosopheSilencieuxDevientInactif() {
        store.record(ev(1, EventType.EATING, 2));
        clock.advance(Duration.ofSeconds(16));

        assertThat(store.snapshot(1).orElseThrow().active()).isFalse();
        assertThat(store.stats().eatingNow()).isZero();
    }

    @Test
    void conserveAuPlusLaCapaciteParPhilosopheSansAccepterDAnciensDoublons() {
        EventType[] cycle = {EventType.HUNGRY, EventType.EATING, EventType.DONE};
        for (int h = 1; h <= 150; h++) {
            store.record(ev(1, cycle[(h - 1) % 3], h));
        }
        assertThat(store.history(1, 1_000).orElseThrow()).hasSize(100);
        assertThat(store.record(ev(1, EventType.HUNGRY, 10))).isEqualTo(RecordResult.DUPLICATE);
        PhilosopherSnapshot s = store.snapshot(1).orElseThrow();
        assertThat(s.received()).isEqualTo(150);
        assertThat(s.missing()).isZero();
        assertThat(s.mealsCompleted()).isEqualTo(50);
    }

    @Test
    void leJournalGlobalEstDansLOrdreDArriveeDuPlusRecentAuPlusAncien() {
        store.record(ev(1, EventType.HUNGRY, 1));
        store.record(ev(2, EventType.HUNGRY, 1));
        store.record(ev(1, EventType.EATING, 2));

        assertThat(store.recent(10)).extracting(ReceivedEvent::arrivalSeq).containsExactly(3L, 2L, 1L);
        assertThat(store.recent(2)).hasSize(2);
    }

    @Test
    void refuseLesEvenementsInvalides() {
        assertThatThrownBy(() -> store.record(ev(0, EventType.HUNGRY, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.record(ev(1, null, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.record(ev(1, EventType.HUNGRY, 0))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void chronogrammeConstruitDesSegmentsContigus() {
        // H=1 HUNGRY à T0+100ms, H=2 EATING à T0+200ms, H=3 DONE à T0+300ms
        store.record(ev(1, EventType.HUNGRY, 1));
        store.record(ev(1, EventType.EATING, 2));
        store.record(ev(1, EventType.DONE, 3));
        clock.now = T0.plusSeconds(1);

        Timeline tl = store.timeline(Duration.ofSeconds(10));
        List<Timeline.Segment> segs = tl.rows().get(0).segments();
        assertThat(segs).extracting(Timeline.Segment::state)
                .containsExactly(PhilosopherState.HUNGRY, PhilosopherState.EATING, PhilosopherState.THINKING);
        assertThat(segs.get(0).end()).isEqualTo(segs.get(1).start());
        assertThat(segs.get(2).end()).isEqualTo(clock.now);
    }

    @Test
    void resetEffaceTout() {
        store.record(ev(1, EventType.HUNGRY, 1));
        store.reset();
        assertThat(store.snapshots()).isEmpty();
        assertThat(store.stats().totalEvents()).isZero();
    }
}
