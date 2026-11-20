package fr.diner.philosopher;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration du philosophe, remplie automatiquement par Spring
 * à partir des variables d'environnement (voir docker-compose.yml) :
 *   PHILOSOPHER_ID            -> id
 *   PHILOSOPHER_SUPERVISORURL -> supervisorUrl
 */
@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherConfig(int id, String supervisorUrl) {
}
