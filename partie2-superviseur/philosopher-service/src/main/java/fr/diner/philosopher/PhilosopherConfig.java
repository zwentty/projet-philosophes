package fr.diner.philosopher;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration du philosophe, remplie automatiquement par Spring
 * à partir des variables d'environnement (voir docker-compose.yml) :
 *   PHILOSOPHER_ID             -> id
 *   PHILOSOPHER_MONITORURL     -> monitorUrl
 *   PHILOSOPHER_SUPERVISORURL  -> supervisorUrl
 *   PHILOSOPHER_FORKS          -> forks          (nombre de fourchettes = nombre de philosophes)
 *   PHILOSOPHER_THINKMINMS ... -> durées en ms
 *   PHILOSOPHER_FORKDELAYMS    -> pause entre la 1re et la 2e fourchette
 *                                 (augmente la probabilité d'interblocage)
 */
@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherConfig(
        int id,
        String monitorUrl,
        String supervisorUrl,
        @DefaultValue("5") int forks,
        @DefaultValue("2000") int thinkMinMs,
        @DefaultValue("6000") int thinkMaxMs,
        @DefaultValue("1000") int eatMinMs,
        @DefaultValue("4000") int eatMaxMs,
        @DefaultValue("0") int forkDelayMs) {

    /** Fourchette gauche : F_i. */
    public int leftFork() {
        return id;
    }

    /** Fourchette droite : F_{i+1}, et F_1 pour le dernier philosophe. */
    public int rightFork() {
        return (id % forks) + 1;
    }
}
