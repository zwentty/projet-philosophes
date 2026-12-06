package fr.diner.philosopher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.recipes.locks.InterProcessMultiLock;
import org.apache.curator.retry.RetryOneTime;
import org.apache.curator.test.TestingServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Partie 3.4 : verrous distribués ZooKeeper, avec un serveur ZooKeeper embarqué. */
class ZookeeperLockTest {

    private static final int N = 5;
    private static final int REPAS = 10;

    private TestingServer zookeeper;

    @BeforeEach
    void demarrerZookeeper() throws Exception {
        zookeeper = new TestingServer(true);
    }

    @AfterEach
    void arreterZookeeper() throws Exception {
        zookeeper.close();
    }

    private CuratorFramework client() throws InterruptedException {
        CuratorFramework c = CuratorFrameworkFactory.newClient(zookeeper.getConnectString(), new RetryOneTime(100));
        c.start();
        c.blockUntilConnected();
        return c;
    }

    private InterProcessMultiLock fourchettesDe(CuratorFramework c, int id) {
        return new InterProcessMultiLock(c, Philosopher.paths(Philosopher.forksOf(id, N)));
    }

    @Test
    void cinqPhilosophesAffamesEnMemeTemps_exclusionMutuelle_sansInterblocage() throws Exception {
        AtomicIntegerArray utiliseePar = new AtomicIntegerArray(N + 1);
        AtomicInteger violations = new AtomicInteger();
        AtomicIntegerArray repas = new AtomicIntegerArray(N + 1);
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(N);
        List<Future<?>> fins = new ArrayList<>();

        for (int i = 1; i <= N; i++) {
            final int id = i;
            fins.add(threads.submit(() -> {
                try (CuratorFramework c = client()) {          // chaque philosophe a sa propre session ZooKeeper
                    InterProcessMultiLock verrous = fourchettesDe(c, id);
                    int[] f = Philosopher.forksOf(id, N);
                    depart.await();
                    for (int k = 0; k < REPAS; k++) {
                        verrous.acquire();
                        for (int fork : f) {
                            if (!utiliseePar.compareAndSet(fork, 0, id)) {
                                violations.incrementAndGet();
                            }
                        }
                        Thread.sleep(5);                       // manger
                        for (int fork : f) {
                            utiliseePar.compareAndSet(fork, id, 0);
                        }
                        repas.incrementAndGet(id);
                        verrous.release();
                    }
                }
                return null;
            }));
        }

        depart.countDown();
        for (Future<?> fin : fins) {
            fin.get(60, TimeUnit.SECONDS);                     // bloqué = interblocage -> échec
        }
        threads.shutdownNow();

        assertEquals(0, violations.get(), "Une fourchette a été utilisée par deux philosophes en même temps");
        for (int i = 1; i <= N; i++) {
            assertEquals(REPAS, repas.get(i), "Le philosophe " + i + " n'a pas mangé tous ses repas");
        }
    }

    @Test
    void unPhilosopheDisparaitEnMangeant_sesFourchettesSontLiberees() throws Exception {
        CuratorFramework p1 = client();
        CuratorFramework p2 = client();

        InterProcessMultiLock fourchettesP1 = fourchettesDe(p1, 1); // F1 et F2
        InterProcessMultiLock fourchettesP2 = fourchettesDe(p2, 2); // F2 et F3 (F2 partagée)

        fourchettesP1.acquire();
        assertFalse(fourchettesP2.acquire(500, TimeUnit.MILLISECONDS), "P2 ne doit pas avoir F2 pendant que P1 mange");

        p1.close(); // P1 "plante" sans rendre ses fourchettes : sa session se ferme, ses nœuds éphémères disparaissent

        assertTrue(fourchettesP2.acquire(10, TimeUnit.SECONDS), "P2 doit obtenir F2 après la disparition de P1");
        fourchettesP2.release();
        p2.close();
    }
}