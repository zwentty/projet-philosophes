package fr.diner.monitor.model;

import java.time.Instant;

/**
 * Événement reçu d'un philosophe (même format JSON que dans philosopher-service).
 *
 * @param philosopherId   identifiant du philosophe émetteur
 * @param philosopherName nom lisible
 * @param incarnation     identifiant de l'exécution du philosophe (change à chaque redémarrage)
 * @param type            HUNGRY, EATING ou DONE
 * @param logicalClock    estampille logique locale au philosophe (1, 2, 3, ...)
 * @param mealNumber      numéro du repas concerné
 * @param physicalTime    heure murale de l'émetteur (affichage uniquement)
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
