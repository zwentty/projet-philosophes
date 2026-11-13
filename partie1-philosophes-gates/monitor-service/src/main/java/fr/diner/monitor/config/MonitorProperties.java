package fr.diner.monitor.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration du moniteur (préfixe {@code monitor}).
 *
 * @param maxEventsPerPhilosopher nombre d'événements conservés par philosophe (les plus anciens sont oubliés)
 * @param recentCapacity          taille du journal global des derniers événements reçus
 * @param inactiveAfter           un philosophe silencieux depuis plus longtemps est considéré inactif
 */
@ConfigurationProperties(prefix = "monitor")
public record MonitorProperties(int maxEventsPerPhilosopher, int recentCapacity, Duration inactiveAfter) {

    public MonitorProperties {
        if (maxEventsPerPhilosopher <= 0) {
            maxEventsPerPhilosopher = 5_000;
        }
        if (recentCapacity <= 0) {
            recentCapacity = 500;
        }
        if (inactiveAfter == null) {
            inactiveAfter = Duration.ofSeconds(15);
        }
    }
}
