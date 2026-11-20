package fr.diner.supervisor;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

/**
 * Gère les fourchettes. Il y a autant de fourchettes que de philosophes, disposées en cercle :
 * le philosophe i utilise la fourchette i (à gauche) et la fourchette i+1 (à droite),
 * le dernier philosophe utilise la fourchette N et la fourchette 1.
 *
 * Plusieurs philosophes peuvent faire une demande en même temps (un thread par requête HTTP).
 * Les méthodes sont donc "synchronized" : c'est le verrou qui protège la section critique.
 * Un seul thread à la fois peut vérifier puis réserver les fourchettes.
 */
@Service
public class ForkService {

    private static final int FREE = 0;

    private final int count;

    // numéro de fourchette -> id du philosophe qui la tient (FREE = libre)
    private final Map<Integer, Integer> owners = new TreeMap<>();

    public ForkService(SupervisorConfig config) {
        this.count = config.philosophers();
        for (int fork = 1; fork <= count; fork++) {
            owners.put(fork, FREE);
        }
    }

    private int leftFork(int philosopherId) {
        return philosopherId;
    }

    private int rightFork(int philosopherId) {
        return philosopherId % count + 1;   // après la fourchette N, on revient à la 1
    }

    /**
     * Section critique : vérifier F_i et F_i+1, puis réserver les deux si elles sont libres.
     * Grâce au verrou, aucun autre philosophe ne peut prendre une fourchette
     * entre la vérification et la réservation.
     *
     * @return true si le philosophe a obtenu les deux fourchettes, false sinon
     */
    public synchronized boolean take(int philosopherId) {
        int left = leftFork(philosopherId);
        int right = rightFork(philosopherId);

        if (owners.get(left) == FREE && owners.get(right) == FREE) {
            owners.put(left, philosopherId);
            owners.put(right, philosopherId);
            return true;
        }
        return false;
    }

    /** Le philosophe rend ses deux fourchettes. */
    public synchronized void release(int philosopherId) {
        int left = leftFork(philosopherId);
        int right = rightFork(philosopherId);

        // On ne libère que les fourchettes que ce philosophe tient vraiment.
        if (owners.get(left) == philosopherId) {
            owners.put(left, FREE);
        }
        if (owners.get(right) == philosopherId) {
            owners.put(right, FREE);
        }
    }

    /** Etat des fourchettes : numéro -> id du philosophe qui la tient (0 = libre). */
    public synchronized Map<Integer, Integer> getForks() {
        return new TreeMap<>(owners);
    }
}
