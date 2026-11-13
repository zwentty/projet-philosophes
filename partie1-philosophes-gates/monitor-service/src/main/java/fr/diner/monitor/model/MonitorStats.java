package fr.diner.monitor.model;

/**
 * Statistiques globales du dîner.
 *
 * @param maxSimultaneousEaters nombre maximal de philosophes observés en train de manger en même temps
 *                              (dans la partie 1, rien ne l'empêche d'atteindre N)
 */
public record MonitorStats(
        int philosophers,
        int active,
        int eatingNow,
        int hungryNow,
        int maxSimultaneousEaters,
        long totalEvents,
        long totalMeals) {
}
