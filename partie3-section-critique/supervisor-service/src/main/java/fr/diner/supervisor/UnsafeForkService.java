package fr.diner.supervisor;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Partie 3.1 : le même superviseur, mais SANS verrou.
 * Activé uniquement avec SUPERVISOR_LOCK=false.
 * Sinon, c'est ForkService (avec verrou, partie 3.2) qui est utilisé, sans aucun changement.
 */
@Service
@Primary
@ConditionalOnProperty(name = "supervisor.lock", havingValue = "false")
public class UnsafeForkService extends ForkService {

    private static final int FREE = 0;

    private final int count;
    // ConcurrentHashMap : la map elle-même ne se corrompt pas,
    // le seul bug observé est donc le "vérifier puis réserver" non atomique.
    private final Map<Integer, Integer> owners = new ConcurrentHashMap<>();
    private final AtomicInteger conflicts = new AtomicInteger();

    public UnsafeForkService(SupervisorConfig config) {
        super(config);
        this.count = config.philosophers();
        for (int fork = 1; fork <= count; fork++) {
            owners.put(fork, FREE);
        }
    }

    private int leftFork(int philosopherId) {
        return philosopherId;
    }

    private int rightFork(int philosopherId) {
        return philosopherId % count + 1;
    }

    /** PAS de synchronized : plusieurs threads Tomcat peuvent exécuter ce code en même temps. */
    @Override
    public boolean take(int philosopherId) {
        int left = leftFork(philosopherId);
        int right = rightFork(philosopherId);

        if (owners.get(left) == FREE && owners.get(right) == FREE) {
            pause(50); // élargit la fenêtre entre la vérification et la réservation

            int previousLeft = owners.put(left, philosopherId);
            int previousRight = owners.put(right, philosopherId);

            if (previousLeft != FREE || previousRight != FREE) {
                int n = conflicts.incrementAndGet();
                System.out.println("CONFLIT n°" + n + " : le philosophe " + philosopherId
                        + " prend une fourchette déjà tenue (gauche=" + previousLeft
                        + ", droite=" + previousRight + ")");
            }
            return true;
        }
        return false;
    }

    @Override
    public void release(int philosopherId) {
        int left = leftFork(philosopherId);
        int right = rightFork(philosopherId);
        if (owners.get(left) == philosopherId) {
            owners.put(left, FREE);
        }
        if (owners.get(right) == philosopherId) {
            owners.put(right, FREE);
        }
    }

    @Override
    public Map<Integer, Integer> getForks() {
        return new TreeMap<>(owners);
    }

    public int getConflicts() {
        return conflicts.get();
    }

    private static void pause(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}