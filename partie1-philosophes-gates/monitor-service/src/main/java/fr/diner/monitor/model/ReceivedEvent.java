package fr.diner.monitor.model;

import java.time.Instant;

/**
 * Événement tel qu'enregistré par le moniteur.
 *
 * @param event      l'événement d'origine
 * @param arrivalSeq numéro d'arrivée global au moniteur (ordre de réception)
 * @param receivedAt instant de réception par le moniteur
 * @param late       vrai si l'événement est arrivé après un événement d'estampille supérieure
 *                   du même philosophe (réordonné grâce à l'horloge logique)
 */
public record ReceivedEvent(PhilosopherEvent event, long arrivalSeq, Instant receivedAt, boolean late) {
}
