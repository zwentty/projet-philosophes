package fr.diner.supervisor;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration du superviseur, remplie automatiquement par Spring
 * à partir des variables d'environnement (voir docker-compose.yml) :
 *   SUPERVISOR_PHILOSOPHERS -> philosophers (nombre de philosophes = nombre de fourchettes)
 */
@ConfigurationProperties(prefix = "supervisor")
public record SupervisorConfig(int philosophers) {
}
