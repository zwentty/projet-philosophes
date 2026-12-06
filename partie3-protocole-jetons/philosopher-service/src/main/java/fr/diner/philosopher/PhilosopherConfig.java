package fr.diner.philosopher;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration d'un philosophe, remplie par Spring à partir des variables d'environnement :
 * PHILOSOPHER_ID      -> id      (numéro de ce philosophe)
 * PHILOSOPHER_COUNT   -> count   (nombre total de philosophes = nombre de fourchettes)
 * PHILOSOPHER_PEERURL -> peerUrl (adresse des autres philosophes, %d = numéro du philosophe)
 */
@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherConfig(int id, int count, String peerUrl) {
}