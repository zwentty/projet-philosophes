package fr.diner.philosopher.model;

/** Vue de l'état d'un philosophe exposée par son API REST. */
public record PhilosopherStatus(
        int id,
        String name,
        long incarnation,
        PhilosopherState state,
        long mealsEaten,
        long logicalClock,
        long publishFailures,
        boolean running) {
}
