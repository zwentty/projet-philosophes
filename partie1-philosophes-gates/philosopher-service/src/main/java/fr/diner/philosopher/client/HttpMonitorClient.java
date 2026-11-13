package fr.diner.philosopher.client;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import fr.diner.philosopher.core.EventPublisher;
import fr.diner.philosopher.model.PhilosopherEvent;

/** Envoie les événements au monitor-service : {@code POST {monitorUrl}/api/events}. */
public class HttpMonitorClient implements EventPublisher {

    private final RestClient restClient;

    /** @param restClient client dont l'URL de base pointe sur le moniteur */
    public HttpMonitorClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public void publish(PhilosopherEvent event) {
        restClient.post()
                .uri("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .body(event)
                .retrieve()
                .toBodilessEntity();
    }
}
