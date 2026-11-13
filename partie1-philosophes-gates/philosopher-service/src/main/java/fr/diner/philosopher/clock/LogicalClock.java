package fr.diner.philosopher.clock;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Horloge logique de Lamport, locale à un philosophe.
 *
 * <ul>
 *   <li>Chaque événement local (HUNGRY, EATING, DONE) incrémente l'horloge : {@link #tick()}.</li>
 *   <li>À la réception d'un message horodaté (utile à partir de la partie 3),
 *       l'horloge devient max(locale, reçue) + 1 : {@link #onReceive(long)}.</li>
 * </ul>
 *
 * La valeur commence à 0 ; le premier événement porte donc l'estampille 1.
 * Les opérations sont atomiques : l'horloge peut être partagée entre threads.
 */
public class LogicalClock {

    private final AtomicLong value = new AtomicLong();

    /** Événement local : incrémente l'horloge et renvoie la nouvelle valeur. */
    public long tick() {
        return value.incrementAndGet();
    }

    /** Réception d'un message portant l'estampille {@code received}. */
    public long onReceive(long received) {
        return value.updateAndGet(local -> Math.max(local, received) + 1);
    }

    /** Valeur courante, sans la modifier. */
    public long current() {
        return value.get();
    }
}
