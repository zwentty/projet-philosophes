package fr.diner.monitor.model;

/** Résultat de l'enregistrement d'un événement par le moniteur. */
public enum RecordResult {
    /** Événement enregistré, arrivé dans l'ordre. */
    ACCEPTED,
    /** Événement enregistré, mais arrivé après un événement plus récent (réordonné). */
    ACCEPTED_LATE,
    /** Estampille déjà reçue pour cette incarnation : ignoré (idempotence). */
    DUPLICATE,
    /** Événement d'une incarnation antérieure du philosophe : ignoré. */
    STALE
}
