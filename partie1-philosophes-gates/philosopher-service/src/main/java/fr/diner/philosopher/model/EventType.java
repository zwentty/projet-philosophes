package fr.diner.philosopher.model;

/** Événements envoyés au moniteur. */
public enum EventType {
    /** Le philosophe a faim (il arrête de penser). */
    HUNGRY,
    /** Le philosophe commence à manger. */
    EATING,
    /** Le philosophe a fini de manger et retourne penser. */
    DONE
}
