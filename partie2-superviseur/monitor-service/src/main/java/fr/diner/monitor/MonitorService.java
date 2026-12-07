package fr.diner.monitor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

/**
 * Garde l'historique des événements de chaque philosophe.
 * "synchronized" : plusieurs philosophes peuvent envoyer un événement en même temps.
 */
@Service
public class MonitorService {

    /**
     * Un événement envoyé par un philosophe.
     * fork : numéro de la fourchette pour FORK_TAKEN / FORK_RELEASED, null sinon.
     */
    public record Event(int philosopherId, String type, long clock, Integer fork) {
    }

    // id du philosophe -> ses événements
    private final Map<Integer, List<Event>> histories = new TreeMap<>();

    public synchronized void addEvent(Event event) {
        List<Event> history = histories.get(event.philosopherId());
        if (history == null) {
            history = new ArrayList<>();
            histories.put(event.philosopherId(), history);
        }
        history.add(event);

        // Les requêtes peuvent arriver dans le désordre :
        // on remet l'historique dans l'ordre de l'horloge logique.
        history.sort(Comparator.comparingLong(Event::clock));
    }

    /** Historique d'un philosophe, trié par horloge logique. */
    public synchronized List<Event> getHistory(int id) {
        return new ArrayList<>(histories.getOrDefault(id, new ArrayList<>()));
    }

    /** Etat actuel de chaque philosophe = état après son dernier événement. */
    public synchronized Map<Integer, PhilosopherState> getStates() {
        Map<Integer, PhilosopherState> states = new TreeMap<>();
        for (Map.Entry<Integer, List<Event>> entry : histories.entrySet()) {
            List<Event> history = entry.getValue();
            Event last = history.get(history.size() - 1);
            states.put(entry.getKey(), PhilosopherState.afterEvent(last.type()));
        }
        return states;
    }
}
