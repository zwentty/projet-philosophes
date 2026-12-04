package fr.diner.supervisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest( //lance le serveur web sur un port aléatoire pour les tests d'intégration
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "supervisor.philosophers=5")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SupervisorApiIntegrationTest { //test d'intégration pour vérifier que les endpoints REST du service de supervision fonctionnent correctement et 
// respectent les règles de réservation et de libération des fourchettes ainsi que l'enregistrement et la récupération des événements des philosophes

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate rest;

    @Test
    void forkEndpointsReserveAndReleaseBothForksOverHttp() { //test que les endpoints REST pour la réservation et la libération des fourchettes fonctionnent correctement et respectent les règles de réservation et de libération des fourchettes
        ResponseEntity<Map> initial = rest.getForEntity(url("/forks"), Map.class);
        assertEquals(HttpStatus.OK, initial.getStatusCode());
        assertNotNull(initial.getBody());
        assertEquals(5, initial.getBody().size());
        assertTrue(initial.getBody().values().stream().allMatch(owner -> ((Number) owner).intValue() == 0));

        ResponseEntity<Boolean> firstTake = rest.postForEntity(url("/forks/1/take"), null, Boolean.class);
        assertEquals(HttpStatus.OK, firstTake.getStatusCode());
        assertEquals(Boolean.TRUE, firstTake.getBody());

        // Philosopher 2 shares fork 2 with philosopher 1, so its request must be refused.
        ResponseEntity<Boolean> conflictingTake = rest.postForEntity(url("/forks/2/take"), null, Boolean.class);
        assertEquals(Boolean.FALSE, conflictingTake.getBody());

        Map takenForks = rest.getForObject(url("/forks"), Map.class);
        assertEquals(1, ((Number) takenForks.get("1")).intValue());
        assertEquals(1, ((Number) takenForks.get("2")).intValue());

        ResponseEntity<Void> release = rest.postForEntity(url("/forks/1/release"), null, Void.class);
        assertEquals(HttpStatus.OK, release.getStatusCode());
        assertEquals(Boolean.TRUE,
                rest.postForObject(url("/forks/2/take"), null, Boolean.class));
    }

    @Test
    void eventEndpointsAcceptEventsAndReturnOrderedHistoryAndCurrentState() { //test que les endpoints REST pour l'enregistrement et la récupération des événements des philosophes fonctionnent correctement et respectent l'ordre de l'horloge logique pour l'historique des événements et déterminent correctement l'état actuel du philosophe
        postEvent(new MonitorService.Event(1, "DONE", 3));
        postEvent(new MonitorService.Event(1, "HUNGRY", 1));
        postEvent(new MonitorService.Event(1, "EATING", 2));

        ResponseEntity<MonitorService.Event[]> history = rest.getForEntity(
                url("/philosophers/1"), MonitorService.Event[].class);
        assertEquals(HttpStatus.OK, history.getStatusCode());
        assertNotNull(history.getBody());
        assertEquals(3, history.getBody().length);
        assertEquals("HUNGRY", history.getBody()[0].type());
        assertEquals("EATING", history.getBody()[1].type());
        assertEquals("DONE", history.getBody()[2].type());

        ResponseEntity<Map> states = rest.getForEntity(url("/philosophers"), Map.class);
        assertEquals(HttpStatus.OK, states.getStatusCode());
        assertNotNull(states.getBody());
        assertEquals("THINKING", states.getBody().get("1"));
        assertFalse(states.getBody().containsKey("2"));
    }

    private void postEvent(MonitorService.Event event) {
        ResponseEntity<Void> response = rest.postForEntity(
                url("/events"), new HttpEntity<>(event), Void.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
