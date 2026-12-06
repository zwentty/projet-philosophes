package fr.diner.philosopher;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

/** Boucle infinie : Penser -> Avoir faim -> Manger -> Penser. */
@Component
public class Philosopher {

    private final PhilosopherConfig config;
    private final TokenProtocol protocol;
    private final Random random = new Random();
    private final AtomicInteger meals = new AtomicInteger();

    public Philosopher(PhilosopherConfig config, TokenProtocol protocol) {
        this.config = config;
        this.protocol = protocol;
    }

    public void live() {
        pause(3000, 4000); // laisse le temps aux autres philosophes de démarrer
        while (true) {
            pause(2000, 6000);                  // penser
            try {
                protocol.acquire();             // avoir faim : attend les deux jetons
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            int[] f = TokenProtocol.forksOf(config.id(), config.count());
            int n = meals.incrementAndGet();
            System.out.println("P" + config.id() + " | EATING avec F" + f[0] + " et F" + f[1] + " (repas n°" + n + ")");
            pause(1000, 4000);                  // manger
            System.out.println("P" + config.id() + " | DONE");
            protocol.release();                 // rend les jetons
        }
    }

    public int meals() {
        return meals.get();
    }

    private void pause(int min, int max) {
        try {
            Thread.sleep(random.nextInt(min, max));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}