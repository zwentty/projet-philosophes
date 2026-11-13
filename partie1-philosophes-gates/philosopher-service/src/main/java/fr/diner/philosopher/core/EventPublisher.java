package fr.diner.philosopher.core;

import fr.diner.philosopher.model.PhilosopherEvent;

/** Envoi des événements d'un philosophe vers le moniteur. */
public interface EventPublisher {

    /**
     * Publie un événement.
     *
     * @throws RuntimeException si l'envoi échoue (moniteur indisponible, timeout...)
     */
    void publish(PhilosopherEvent event);
}
