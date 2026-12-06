package fr.diner.philosopher;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.diner.philosopher.Messages.Release;
import fr.diner.philosopher.Messages.Request;
import fr.diner.philosopher.Messages.Token;

/** Partie 3.3 : 5 philosophes affamés en même temps, messages échangés en mémoire (sans HTTP). */
class TokenProtocolTest {

    private static final int N = 5;
    private static final int REPAS = 20;

    private final TokenProtocol[] p = new TokenProtocol[N + 1];

    @BeforeEach
    void setUp() {
        // Faux réseau : un "envoi" appelle directement la méthode du philosophe destinataire.
        Transport enMemoire = (to, path, body, maxTries) -> {
            switch (path) {
                case "/request" -> p[to].onRequest((Request) body);
                case "/token" -> p[to].onToken((Token) body);
                case "/release" -> p[to].onRelease((Release) body);
                default -> throw new IllegalArgumentException(path);
            }
        };
        for (int i = 1; i <= N; i++) {
            p[i] = new TokenProtocol(new PhilosopherConfig(i, N, "inutile"), enMemoire);
        }
    }

    @Test
    void cinqPhilosophesAffamesEnMemeTemps_exclusionMutuelle_sansInterblocage_sansFamine() throws Exception {
        AtomicIntegerArray utiliseePar = new AtomicIntegerArray(N + 1); // fourchette -> qui mange avec (0 = personne)
        AtomicInteger violations = new AtomicInteger();
        AtomicIntegerArray repas = new AtomicIntegerArray(N + 1);
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(N);
        List<Future<?>> fins = new ArrayList<>();

        for (int i = 1; i <= N; i++) {
            final int id = i;
            fins.add(threads.submit(() -> {
                depart.await();
                int[] f = TokenProtocol.forksOf(id, N);
                for (int k = 0; k < REPAS; k++) {
                    p[id].acquire();
                    for (int fork : f) {
                        if (!utiliseePar.compareAndSet(fork, 0, id)) {
                            violations.incrementAndGet(); // quelqu'un mange déjà avec cette fourchette !
                        }
                    }
                    Thread.sleep(2); // manger
                    for (int fork : f) {
                        utiliseePar.compareAndSet(fork, id, 0);
                    }
                    repas.incrementAndGet(id);
                    p[id].release();
                }
                return null;
            }));
        }

        depart.countDown(); // tout le monde a faim en même temps
        for (Future<?> fin : fins) {
            fin.get(30, TimeUnit.SECONDS); // bloqué plus de 30 s = interblocage -> le test échoue
        }
        threads.shutdownNow();

        assertEquals(0, violations.get(), "Une fourchette a été utilisée par deux philosophes en même temps");
        for (int i = 1; i <= N; i++) {
            assertEquals(REPAS, repas.get(i), "Le philosophe " + i + " n'a pas mangé tous ses repas");
        }
    }
}
