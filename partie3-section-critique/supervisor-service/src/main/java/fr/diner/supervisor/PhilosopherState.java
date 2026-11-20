package fr.diner.supervisor;

/** Etats possibles d'un philosophe. */
public enum PhilosopherState {
    THINKING,
    HUNGRY,
    EATING;

    /** Etat du philosophe après un événement HUNGRY, EATING ou DONE. */
    public static PhilosopherState afterEvent(String type) {
        if (type.equals("HUNGRY")) {
            return HUNGRY;
        }
        if (type.equals("EATING")) {
            return EATING;
        }
        return THINKING;   // DONE
    }
}
