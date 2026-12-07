package fr.diner.monitor;

/** Etats possibles d'un philosophe. */
public enum PhilosopherState {
    THINKING,
    HUNGRY,
    EATING;

    /**
     * Etat du philosophe après un événement.
     * Cycle : HUNGRY, FORK_TAKEN, FORK_TAKEN, EATING, DONE, FORK_RELEASED, FORK_RELEASED
     */
    public static PhilosopherState afterEvent(String type) {
        switch (type) {
            case "HUNGRY":
            case "FORK_TAKEN":      // il a faim et rassemble ses fourchettes
                return HUNGRY;
            case "EATING":
                return EATING;
            default:                // DONE, FORK_RELEASED
                return THINKING;
        }
    }
}
