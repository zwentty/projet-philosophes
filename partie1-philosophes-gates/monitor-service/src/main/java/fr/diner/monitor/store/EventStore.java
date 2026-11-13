package fr.diner.monitor.store;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import fr.diner.monitor.config.MonitorProperties;
import fr.diner.monitor.model.MonitorStats;
import fr.diner.monitor.model.PhilosopherEvent;
import fr.diner.monitor.model.PhilosopherSnapshot;
import fr.diner.monitor.model.PhilosopherState;
import fr.diner.monitor.model.ReceivedEvent;
import fr.diner.monitor.model.RecordResult;
import fr.diner.monitor.model.Timeline;

/**
 * Mémoire du moniteur.
 *
 * <p>Les requêtes HTTP des philosophes sont traitées en parallèle par les threads de Tomcat :
 * toutes les méthodes publiques sont donc {@code synchronized} (une seule section critique
 * protège l'état partagé). Le débit d'événements est faible, ce verrou unique suffit.
 *
 * <p>Ordre des événements :
 * <ul>
 *   <li>pour un même philosophe, l'ordre est celui de son horloge logique (ordre total local) ;</li>
 *   <li>entre deux philosophes différents, il n'existe aucune relation causale dans la partie 1
 *       (ils n'échangent aucun message) : leurs événements sont concurrents au sens de Lamport.
 *       Le journal global est donc présenté dans l'ordre d'arrivée, à titre indicatif.</li>
 * </ul>
 */
@Component
public class EventStore {

    private static final Logger log = LoggerFactory.getLogger(EventStore.class);

    private final MonitorProperties props;
    private final Clock clock;

    private final Map<Integer, PhilosopherTrack> tracks = new TreeMap<>();
    private final Deque<ReceivedEvent> recent = new ArrayDeque<>();
    private long arrivalSeq;
    private int maxSimultaneousEaters;

    public EventStore(MonitorProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    public synchronized RecordResult record(PhilosopherEvent e) {
        validate(e);
        Instant now = clock.instant();
        PhilosopherTrack track = tracks.computeIfAbsent(e.philosopherId(), PhilosopherTrack::new);

        if (track.hasData() && e.incarnation() < track.incarnation) {
            log.debug("Événement d'une ancienne incarnation ignoré : {}", e);
            return RecordResult.STALE;
        }
        if (track.hasData() && e.incarnation() > track.incarnation) {
            log.info("Philosophe {} redémarré (incarnation {} -> {})", e.philosopherId(), track.incarnation, e.incarnation());
            track.restart(e.incarnation());
        }
        track.incarnation = e.incarnation();
        track.lastSeen = now;
        if (e.philosopherName() != null && !e.philosopherName().isBlank()) {
            track.name = e.philosopherName();
        }

        if (track.isDuplicate(e.logicalClock())) {
            track.duplicates++;
            return RecordResult.DUPLICATE;
        }

        boolean late = e.logicalClock() < track.maxClock;
        ReceivedEvent received = new ReceivedEvent(e, ++arrivalSeq, now, late);
        track.add(received, props.maxEventsPerPhilosopher());

        recent.addFirst(received);
        while (recent.size() > props.recentCapacity()) {
            recent.removeLast();
        }

        int eating = count(PhilosopherState.EATING, now);
        maxSimultaneousEaters = Math.max(maxSimultaneousEaters, eating);
        return late ? RecordResult.ACCEPTED_LATE : RecordResult.ACCEPTED;
    }

    private static void validate(PhilosopherEvent e) {
        if (e == null) {
            throw new IllegalArgumentException("Événement absent");
        }
        if (e.philosopherId() < 1) {
            throw new IllegalArgumentException("philosopherId doit être >= 1");
        }
        if (e.type() == null) {
            throw new IllegalArgumentException("type est obligatoire (HUNGRY, EATING ou DONE)");
        }
        if (e.logicalClock() < 1) {
            throw new IllegalArgumentException("logicalClock doit être >= 1");
        }
    }

    private int count(PhilosopherState state, Instant now) {
        int n = 0;
        for (PhilosopherTrack t : tracks.values()) {
            if (t.currentState() == state && t.isActive(now, props.inactiveAfter())) {
                n++;
            }
        }
        return n;
    }

    public synchronized List<PhilosopherSnapshot> snapshots() {
        Instant now = clock.instant();
        return tracks.values().stream().map(t -> t.snapshot(now, props.inactiveAfter())).toList();
    }

    public synchronized Optional<PhilosopherSnapshot> snapshot(int id) {
        PhilosopherTrack t = tracks.get(id);
        return t == null ? Optional.empty() : Optional.of(t.snapshot(clock.instant(), props.inactiveAfter()));
    }

    /** Historique reconstruit d'un philosophe (trié par horloge logique), limité aux {@code limit} derniers. */
    public synchronized Optional<List<ReceivedEvent>> history(int id, int limit) {
        PhilosopherTrack t = tracks.get(id);
        return t == null ? Optional.empty() : Optional.of(List.copyOf(t.lastEvents(limit)));
    }

    /** Derniers événements reçus, tous philosophes confondus, du plus récent au plus ancien (ordre d'arrivée). */
    public synchronized List<ReceivedEvent> recent(int limit) {
        return recent.stream().limit(Math.max(0, limit)).toList();
    }

    public synchronized MonitorStats stats() {
        Instant now = clock.instant();
        int active = 0;
        long meals = 0;
        for (PhilosopherTrack t : tracks.values()) {
            if (t.isActive(now, props.inactiveAfter())) {
                active++;
            }
            meals += t.mealsCompleted;
        }
        return new MonitorStats(tracks.size(), active, count(PhilosopherState.EATING, now),
                count(PhilosopherState.HUNGRY, now), maxSimultaneousEaters, arrivalSeq, meals);
    }

    /**
     * Chronogramme sur les {@code window} dernières secondes. Les segments sont construits dans l'ordre
     * de l'horloge logique ; les instants physiques des philosophes ne servent qu'au placement graphique.
     */
    public synchronized Timeline timeline(Duration window) {
        Instant to = clock.instant();
        Instant from = to.minus(window);
        List<Timeline.Row> rows = new ArrayList<>();
        for (PhilosopherTrack t : tracks.values()) {
            List<Timeline.Segment> segments = new ArrayList<>();
            Instant end = t.isActive(to, props.inactiveAfter()) ? to : t.lastSeen;
            for (ReceivedEvent r : t.history.descendingMap().values()) {
                Instant start = r.event().physicalTime();
                if (start == null) {
                    continue;
                }
                if (end != null && end.isAfter(from) && start.isBefore(end)) {
                    // Rognage sur la fenêtre (les horloges physiques peuvent légèrement dériver).
                    Instant clippedStart = start.isBefore(from) ? from : start;
                    Instant clippedEnd = end.isAfter(to) ? to : end;
                    if (clippedStart.isBefore(clippedEnd)) {
                        segments.add(0, new Timeline.Segment(r.event().type().resultingState(),
                                clippedStart, clippedEnd, r.event().logicalClock()));
                    }
                }
                if (!start.isAfter(from)) {
                    break;
                }
                end = start;
            }
            rows.add(new Timeline.Row(t.id, t.name, segments));
        }
        return new Timeline(from, to, rows);
    }

    public synchronized void reset() {
        tracks.clear();
        recent.clear();
        arrivalSeq = 0;
        maxSimultaneousEaters = 0;
    }
}
