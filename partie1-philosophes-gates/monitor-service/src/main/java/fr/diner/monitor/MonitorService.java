package fr.diner.monitor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

/**
 * Mémorise les événements des philosophes et reconstruit leur historique.
 *
 * Les requêtes HTTP arrivent en parallèle (un thread Tomcat par requête) et pas
 * forcément dans l'ordre : les méthodes sont donc synchronized, et l'historique de
 * chaque philosophe est trié selon son horloge logique.
 */
@Service
public class MonitorService {

    /** Événement envoyé par un philosophe. */
    public record Event(int philosopherId, String name, String type, long clock) {
    }

    /** Vue courante d'un philosophe pour le tableau de bord. */
    public record Philosopher(int id, String name, PhilosopherState state, long clock, long meals) {
    }

    private final Map<Integer, List<Event>> histories = new TreeMap<>();

    public synchronized void record(Event event) {
        PhilosopherState.after(event.type());   // rejette un type inconnu
        List<Event> history = histories.computeIfAbsent(event.philosopherId(), id -> new ArrayList<>());
        history.add(event);
        history.sort(Comparator.comparingLong(Event::clock));
    }

    /** Historique d'un philosophe, dans l'ordre de son horloge logique. */
    public synchronized List<Event> history(int id) {
        return List.copyOf(histories.getOrDefault(id, List.of()));
    }

    /** État de chaque philosophe = celui qui suit son dernier événement (plus grande estampille). */
    public synchronized List<Philosopher> philosophers() {
        List<Philosopher> result = new ArrayList<>();
        histories.forEach((id, history) -> {
            Event last = history.get(history.size() - 1);
            long meals = history.stream().filter(e -> e.type().equals("DONE")).count();
            result.add(new Philosopher(id, last.name(), PhilosopherState.after(last.type()), last.clock(), meals));
        });
        return result;
    }
}
