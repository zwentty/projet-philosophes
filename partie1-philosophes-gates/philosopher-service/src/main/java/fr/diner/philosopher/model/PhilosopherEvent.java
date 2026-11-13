package fr.diner.philosopher.model;

import java.time.Instant;

/**
 * Événement envoyé au monitor-service.
 *
 * @param philosopherId   identifiant du philosophe émetteur
 * @param philosopherName nom lisible du philosophe
 * @param incarnation     identifiant de l'exécution courante (instant de démarrage en ms) :
 *                        permet au moniteur de détecter un redémarrage, qui remet l'horloge à 0
 * @param type            HUNGRY, EATING ou DONE
 * @param logicalClock    estampille de l'horloge logique locale (1, 2, 3, ...)
 * @param mealNumber      numéro du repas auquel se rapporte l'événement
 * @param physicalTime    heure murale de l'émetteur, utilisée uniquement pour l'affichage
 */
public record PhilosopherEvent(
        int philosopherId,
        String philosopherName,
        long incarnation,
        EventType type,
        long logicalClock,
        long mealNumber,
        Instant physicalTime) {
}
