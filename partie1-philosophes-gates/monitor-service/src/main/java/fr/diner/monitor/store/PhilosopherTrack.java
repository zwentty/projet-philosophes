package fr.diner.monitor.store;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import fr.diner.monitor.model.EventType;
import fr.diner.monitor.model.PhilosopherSnapshot;
import fr.diner.monitor.model.PhilosopherState;
import fr.diner.monitor.model.ReceivedEvent;

/**
 * Historique d'un philosophe, indexé par estampille logique.
 *
 * <p>L'historique est une {@link TreeMap} triée par horloge logique : quel que soit l'ordre
 * d'arrivée des requêtes HTTP, l'historique est toujours reconstruit dans l'ordre dans lequel
 * le philosophe a produit ses événements.
 *
 * <p>Classe non thread-safe : tous les accès sont protégés par le verrou de {@link EventStore}.
 */
final class PhilosopherTrack {

    private static final int MAX_ANOMALIES = 50;

    final int id;
    String name;
    long incarnation;
    final NavigableMap<Long, ReceivedEvent> history = new TreeMap<>();

    long received;
    long maxClock;
    long evictedUpTo;
    long late;
    long duplicates;
    long mealsCompleted;
    int restarts;
    Instant lastSeen;
    final Deque<String> anomalies = new ArrayDeque<>();

    PhilosopherTrack(int id) {
        this.id = id;
        this.name = "Philosophe-" + id;
    }

    boolean hasData() {
        return received > 0;
    }

    boolean isDuplicate(long clock) {
        return clock <= evictedUpTo || history.containsKey(clock);
    }

    /** Nouvelle incarnation (le philosophe a redémarré) : on repart d'un historique vide. */
    void restart(long newIncarnation) {
        history.clear();
        received = 0;
        maxClock = 0;
        evictedUpTo = 0;
        late = 0;
        duplicates = 0;
        mealsCompleted = 0;
        anomalies.clear();
        restarts++;
        incarnation = newIncarnation;
        addAnomaly("Redémarrage détecté (incarnation " + newIncarnation + ")");
    }

    void add(ReceivedEvent r, int capacity) {
        long clock = r.event().logicalClock();
        history.put(clock, r);
        received++;
        maxClock = Math.max(maxClock, clock);
        if (r.late()) {
            late++;
        }
        if (r.event().type() == EventType.DONE) {
            mealsCompleted++;
        }
        checkTransition(history.lowerEntry(clock), r);
        Map.Entry<Long, ReceivedEvent> next = history.higherEntry(clock);
        if (next != null) {
            checkTransition(Map.entry(clock, r), next.getValue());
        }
        while (history.size() > capacity) {
            evictedUpTo = history.pollFirstEntry().getKey();
        }
    }

    private void checkTransition(Map.Entry<Long, ReceivedEvent> previous, ReceivedEvent current) {
        if (previous == null) {
            return;
        }
        long prevClock = previous.getKey();
        long curClock = current.event().logicalClock();
        // On ne peut juger que deux estampilles consécutives : s'il y a un trou, des événements manquent.
        if (curClock != prevClock + 1) {
            return;
        }
        EventType prevType = previous.getValue().event().type();
        EventType curType = current.event().type();
        if (prevType.expectedNext() != curType) {
            addAnomaly("Transition invalide H=" + prevClock + " " + prevType + " -> H=" + curClock + " " + curType);
        }
    }

    private void addAnomaly(String message) {
        anomalies.addLast(message);
        while (anomalies.size() > MAX_ANOMALIES) {
            anomalies.removeFirst();
        }
    }

    PhilosopherState currentState() {
        return history.isEmpty()
                ? PhilosopherState.UNKNOWN
                : history.lastEntry().getValue().event().type().resultingState();
    }

    boolean isActive(Instant now, java.time.Duration inactiveAfter) {
        return lastSeen != null && !lastSeen.plus(inactiveAfter).isBefore(now);
    }

    /** Événements jamais reçus : l'horloge démarre à 1, donc on attend les estampilles 1..maxClock. */
    long missing() {
        return maxClock - received;
    }

    List<ReceivedEvent> lastEvents(int limit) {
        List<ReceivedEvent> all = new ArrayList<>(history.values());
        return all.subList(Math.max(0, all.size() - limit), all.size());
    }

    PhilosopherSnapshot snapshot(Instant now, java.time.Duration inactiveAfter) {
        return new PhilosopherSnapshot(id, name, incarnation, currentState(), isActive(now, inactiveAfter),
                mealsCompleted, maxClock, received, missing(), late, duplicates, restarts, lastSeen,
                List.copyOf(anomalies));
    }
}
