package fr.diner.supervisor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

/**
 * Failles liées à la concurrence :
 *  1. condition de course : une même fourchette attribuée à plusieurs philosophes ;
 *  2. interblocage : chacun tient sa fourchette gauche et attend la droite.
 */
class SupervisorConcurrencyTest {

    /**
     * FAILLE : "vérifier si libre" puis "attribuer" n'est pas atomique.
     * 10 philosophes demandent F1 au même instant ; plusieurs obtiennent "true".
     * race-delay-ms = 50 élargit la fenêtre pour que le test soit reproductible.
     */
    @Test
    void faille_memeFourchetteAttribueeAPlusieursPhilosophes() throws Exception {
        SupervisorService supervisor = new SupervisorService(5, 50);
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();

        for (int p = 1; p <= threads; p++) {
            int philosopher = p;
            pool.submit(() -> {
                start.await();                         // tout le monde part en même temps
                if (supervisor.take(1, philosopher)) {
                    successes.incrementAndGet();
                }
                return null;
            });
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

        System.out.println("F1 attribuée " + successes.get() + " fois au lieu d'une seule");
        assertThat(successes.get()).isGreaterThan(1);
    }

    /**
     * FAILLE : interblocage.
     * Les 5 philosophes prennent leur fourchette gauche (F_i) en même temps,
     * puis essaient la droite (F_{i+1}) pendant 1 s : elle est tenue par le voisin.
     * Personne ne mange, personne ne relâche -> blocage définitif.
     */
    @Test
    void faille_interblocageQuandTousPrennentLaGauche() throws Exception {
        int n = 5;
        SupervisorService supervisor = new SupervisorService(n, 0);
        CyclicBarrier allHoldLeft = new CyclicBarrier(n);
        ExecutorService pool = Executors.newFixedThreadPool(n);
        List<Future<Boolean>> ate = new ArrayList<>();

        for (int p = 1; p <= n; p++) {
            int philosopher = p;
            int left = p;
            int right = (p % n) + 1;
            ate.add(pool.submit(() -> {
                assertThat(supervisor.take(left, philosopher)).isTrue();
                allHoldLeft.await();                   // chacun tient sa gauche
                long deadline = System.currentTimeMillis() + 1000;
                while (System.currentTimeMillis() < deadline) {
                    if (supervisor.isFree(right) && supervisor.take(right, philosopher)) {
                        return true;                   // a pu manger
                    }
                    Thread.sleep(20);
                }
                return false;                          // a abandonné : bloqué
            }));
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

        for (Future<Boolean> f : ate) {
            assertThat(f.get()).as("aucun philosophe ne doit avoir mangé").isFalse();
        }
        // Toutes les fourchettes sont prises, chacune par "son" philosophe gauche
        for (int f = 1; f <= n; f++) {
            assertThat(supervisor.owners().get(f)).isEqualTo(f);
        }
    }
}
