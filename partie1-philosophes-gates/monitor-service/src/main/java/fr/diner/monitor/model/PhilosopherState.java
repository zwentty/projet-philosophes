package fr.diner.monitor.model;

/** État d'un philosophe tel que reconstruit par le moniteur. */
public enum PhilosopherState {
    THINKING,
    HUNGRY,
    EATING,
    /** Aucun événement reçu pour l'instant. */
    UNKNOWN
}
