package fr.diner.philosopher;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.locks.InterProcessMultiLock;
import org.springframework.stereotype.Component;

/**
 * Partie 3.4 : un philosophe qui utilise les verrous distribués de ZooKeeper (Apache Curator).
 *
 * - Chaque fourchette est un verrou ZooKeeper : /diner/fourchettes/F1, /diner/fourchettes/F2, ...
 * - Prendre une fourchette = créer un nœud séquentiel ÉPHÉMÈRE ; le plus petit numéro a le verrou,
 *   les autres attendent dans l'ordre d'arrivée (FIFO -> équité).
 * - Si le philosophe plante, sa session expire et ses nœuds disparaissent : fourchettes libérées.
 * - Les deux fourchettes sont toujours prises dans l'ordre croissant -> pas d'attente circulaire,
 *   donc pas d'interblocage.
 */
@Component
public class Philosopher {

    private final PhilosopherConfig config;
    private final int[] myForks;
    private final InterProcessMultiLock forks;
    private final Random random = new Random();
    private final AtomicInteger meals = new AtomicInteger();
    private volatile String state = "THINKING";

    public Philosopher(PhilosopherConfig config, CuratorFramework curator) {
        this.config = config;
        this.myForks = forksOf(config.id(), config.count());
        this.forks = new InterProcessMultiLock(curator, paths(myForks));
    }

    /** Règle d'attribution : F_i et F_(i mod N)+1, triées dans l'ordre croissant. */
    public static int[] forksOf(int i, int n) {
        int a = i;
        int b = i % n + 1;
        return new int[] { Math.min(a, b), Math.max(a, b) };
    }

    /** Chemins ZooKeeper des verrous des fourchettes. */
    public static List<String> paths(int[] forks) {
        return Arrays.stream(forks).mapToObj(f -> "/diner/fourchettes/F" + f).toList();
    }

    public void live() {
        while (true) {
            state = "THINKING";
            pause(2000, 6000);

            state = "HUNGRY";
            log("HUNGRY, attend F" + myForks[0] + " puis F" + myForks[1]);
            try {
                forks.acquire();                 // bloque jusqu'à obtenir les deux verrous
            } catch (Exception e) {
                log("erreur ZooKeeper (" + e.getMessage() + "), on réessaie");
                pause(1000, 2000);
                continue;
            }

            state = "EATING";
            int n = meals.incrementAndGet();
            log("EATING avec F" + myForks[0] + " et F" + myForks[1] + " (repas n°" + n + ")");
            pause(1000, 4000);

                       log("DONE");                         // écrit AVANT de rendre les fourchettes : traces lisibles
            try {
                forks.release();                 // supprime les nœuds : les suivants sont réveillés
            } catch (Exception e) {
                log("erreur à la libération (" + e.getMessage() + ")");
            }
        }
    }

    public int meals() {
        return meals.get();
    }

    public String state() {
        return state;
    }

    public int[] myForks() {
        return myForks;
    }

    private void log(String msg) {
        System.out.println("Philosophe " + config.id() + " | " + msg);
    }

    private void pause(int min, int max) {
        try {
            Thread.sleep(random.nextInt(min, max));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
