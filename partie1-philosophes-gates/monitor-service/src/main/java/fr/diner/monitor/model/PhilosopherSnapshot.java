package fr.diner.monitor.model;

import java.time.Instant;
import java.util.List;

/**
 * Vue synthétique d'un philosophe, reconstruite à partir de ses événements.
 *
 * @param state       état déduit du dernier événement (au sens de l'horloge logique)
 * @param active      faux si aucun événement reçu depuis {@code monitor.inactive-after}
 * @param lastClock   plus grande estampille reçue
 * @param received    nombre d'événements distincts reçus
 * @param missing     estampilles jamais reçues (perdues, ou émises avant le démarrage du moniteur)
 * @param late        événements arrivés dans le désordre puis réordonnés
 * @param duplicates  événements reçus en double (ignorés)
 * @param restarts    redémarrages détectés (changement d'incarnation)
 * @param anomalies   incohérences détectées (transition invalide entre deux estampilles consécutives...)
 */
public record PhilosopherSnapshot(
        int id,
        String name,
        long incarnation,
        PhilosopherState state,
        boolean active,
        long mealsCompleted,
        long lastClock,
        long received,
        long missing,
        long late,
        long duplicates,
        int restarts,
        Instant lastSeen,
        List<String> anomalies) {
}
