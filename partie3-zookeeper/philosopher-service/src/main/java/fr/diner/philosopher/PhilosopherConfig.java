package fr.diner.philosopher;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration d'un philosophe, remplie à partir des variables d'environnement :
 * PHILOSOPHER_ID        -> id        (numéro du philosophe)
 * PHILOSOPHER_COUNT     -> count     (nombre de philosophes = nombre de fourchettes)
 * PHILOSOPHER_ZOOKEEPER -> zookeeper (adresse du serveur ZooKeeper, ex : zookeeper:2181)
 */
@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherConfig(int id, int count, String zookeeper) {
}
