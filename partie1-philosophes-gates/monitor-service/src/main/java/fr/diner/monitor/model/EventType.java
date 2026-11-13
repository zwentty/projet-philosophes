package fr.diner.monitor.model;

/** Événements émis par les philosophes. */
public enum EventType {
    HUNGRY,
    EATING,
    DONE;

    /** État dans lequel se trouve le philosophe juste après cet événement. */
    public PhilosopherState resultingState() {
        return switch (this) {
            case HUNGRY -> PhilosopherState.HUNGRY;
            case EATING -> PhilosopherState.EATING;
            case DONE -> PhilosopherState.THINKING;
        };
    }

    /** Événement attendu juste après celui-ci dans le cycle HUNGRY -> EATING -> DONE -> HUNGRY. */
    public EventType expectedNext() {
        return switch (this) {
            case HUNGRY -> EATING;
            case EATING -> DONE;
            case DONE -> HUNGRY;
        };
    }
}
