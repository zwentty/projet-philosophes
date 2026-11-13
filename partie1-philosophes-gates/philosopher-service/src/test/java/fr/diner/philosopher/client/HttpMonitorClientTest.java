package fr.diner.philosopher.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import fr.diner.philosopher.model.EventType;
import fr.diner.philosopher.model.PhilosopherEvent;

class HttpMonitorClientTest {

    private MockRestServiceServer server;
    private HttpMonitorClient client;

    private final PhilosopherEvent event = new PhilosopherEvent(
            2, "Platon", 123L, EventType.HUNGRY, 7, 3, Instant.parse("2026-01-01T12:00:00Z"));

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://monitor:8080");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new HttpMonitorClient(builder.build());
    }

    @Test
    void envoieLEvenementEnJsonAuMoniteur() {
        server.expect(requestTo("http://monitor:8080/api/events"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.philosopherId").value(2))
                .andExpect(jsonPath("$.philosopherName").value("Platon"))
                .andExpect(jsonPath("$.incarnation").value(123))
                .andExpect(jsonPath("$.type").value("HUNGRY"))
                .andExpect(jsonPath("$.logicalClock").value(7))
                .andExpect(jsonPath("$.mealNumber").value(3))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.publish(event);

        server.verify();
    }

    @Test
    void propageLErreurSiLeMoniteurEchoue() {
        server.expect(requestTo("http://monitor:8080/api/events")).andRespond(withServerError());

        assertThatThrownBy(() -> client.publish(event)).isInstanceOf(RestClientException.class);
    }
}
