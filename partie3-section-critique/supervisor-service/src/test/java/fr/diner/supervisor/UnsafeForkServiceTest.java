package fr.diner.supervisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/** Partie 3.1 : compare la version sans verrou et la version avec verrou. */
class UnsafeForkServiceTest {

    @Test
    void sansVerrou_deuxVoisinsPeuventObtenirLaMemeFourchette() throws Exception {
        boolean bugObserve = false;
        for (int essai = 0; essai < 20 && !bugObserve; essai++) {
            UnsafeForkService forks = new UnsafeForkService(new SupervisorConfig(5));
            if (demandesSimultanees(forks) == 2) {
                bugObserve = true; // les philosophes 1 et 2 ont TOUS LES DEUX eu la fourchette 2
            }
        }
        assertTrue(bugObserve, "Sans verrou, on devrait observer au moins un conflit");
    }

    @Test
    void avecVerrou_unSeulDesDeuxVoisinsObtientLaFourchette() throws Exception {
        for (int essai = 0; essai < 20; essai++) {
            ForkService forks = new ForkService(new SupervisorConfig(5));
            assertEquals(1, demandesSimultanees(forks));
        }
    }

    /** Les philosophes 1 et 2 (qui partagent la fourchette 2) demandent exactement en même temps. */
    private static int demandesSimultanees(ForkService forks) throws Exception {
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        Future<Boolean> p1 = threads.submit(() -> { depart.await(); return forks.take(1); });
        Future<Boolean> p2 = threads.submit(() -> { depart.await(); return forks.take(2); });
        depart.countDown(); // top départ
        int succes = (p1.get() ? 1 : 0) + (p2.get() ? 1 : 0);
        threads.shutdown();
        return succes;
    }
}