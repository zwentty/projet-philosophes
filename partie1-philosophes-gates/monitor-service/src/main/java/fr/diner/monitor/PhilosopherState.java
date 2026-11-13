package fr.diner.monitor;

/** États possibles d'un philosophe : Penser -> Avoir faim -> Manger -> Penser. */
public enum PhilosopherState {
    THINKING,
    HUNGRY,
    EATING;

    /** État du philosophe juste après l'événement reçu (HUNGRY, EATING ou DONE). */
    public static PhilosopherState after(String event) {
        if (event == null) {
            throw new IllegalArgumentException("type manquant (HUNGRY, EATING ou DONE)");
        }
        return switch (event) {
            case "HUNGRY" -> HUNGRY;
            case "EATING" -> EATING;
            case "DONE" -> THINKING;
            default -> throw new IllegalArgumentException("Événement inconnu : " + event);
        };
    }
}
