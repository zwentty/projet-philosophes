package fr.diner.philosopher.config;

import java.time.Duration;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration d'un philosophe (préfixe {@code philosopher} dans application.yml).
 * Chaque instance est lancée avec un identifiant différent, par exemple :
 * {@code java -jar philosopher-service.jar --server.port=8082 --philosopher.id=2}
 * ou via les variables d'environnement {@code PHILOSOPHER_ID}, {@code MONITOR_URL}...
 *
 * @param id          identifiant unique du philosophe (>= 1)
 * @param name        nom affiché ; "Philosophe-{id}" si absent
 * @param monitorUrl  URL de base du monitor-service
 * @param httpTimeout délai max de connexion / lecture vers le moniteur
 * @param autoStart   démarre la boucle de vie au lancement de l'application
 * @param think       durée de réflexion
 * @param hungry      délai entre "avoir faim" et "manger" (aucune ressource à attendre ici :
 *                    ce délai sert seulement à rendre l'état visible sur le tableau de bord)
 * @param eat         durée du repas
 */
@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherProperties(
        int id,
        String name,
        String monitorUrl,
        Duration httpTimeout,
        boolean autoStart,
        DurationRange think,
        DurationRange hungry,
        DurationRange eat) {

    public PhilosopherProperties {
        if (id < 1) {
            throw new IllegalArgumentException("philosopher.id doit être >= 1 (reçu : " + id + ")");
        }
        if (name == null || name.isBlank()) {
            name = "Philosophe-" + id;
        }
        Objects.requireNonNull(monitorUrl, "philosopher.monitor-url est obligatoire");
        if (httpTimeout == null) {
            httpTimeout = Duration.ofSeconds(1);
        }
        Objects.requireNonNull(think, "philosopher.think est obligatoire");
        Objects.requireNonNull(hungry, "philosopher.hungry est obligatoire");
        Objects.requireNonNull(eat, "philosopher.eat est obligatoire");
    }
}
