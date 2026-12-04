package fr.diner.philosopher;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class PhilosopherResilienceTest {

    private static final String SUPERVISOR_URL = "http://supervisor-unavailable:8080";

    private RestTemplate restTemplate;
    private PhilosopherService service;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        service = new PhilosopherService(new PhilosopherConfig(1, SUPERVISOR_URL), restTemplate);
    }

    @Test
    void failedForkRequestReturnsFalseSoThePhilosopherCanRetry() { //test que si la demande de réservation de fourchettes échoue, la méthode takeForks retourne false pour que le philosophe puisse réessayer
        when(restTemplate.postForObject(
                eq(SUPERVISOR_URL + "/forks/1/take"), isNull(), eq(Boolean.class)))
                .thenThrow(new ResourceAccessException("Supervisor unavailable", new IOException("Connection refused")));

        assertFalse(service.takeForks());
    }

    @Test
    void releaseFailureDoesNotCrashThePhilosopher() { //test que si la demande de libération de fourchettes échoue, la méthode releaseForks ne fait pas crasher le philosophe
        doThrow(new ResourceAccessException("Supervisor unavailable", new IOException("Connection refused")))
                .when(restTemplate).postForObject(
                        eq(SUPERVISOR_URL + "/forks/1/release"), isNull(), eq(Void.class));

        assertDoesNotThrow(() -> service.releaseForks());
    }

    @Test
    void eventDeliveryFailureDoesNotCrashThePhilosopher() { //test que si la livraison d'événements échoue, la méthode sendEvent ne fait pas crasher le philosophe
        when(restTemplate.postForObject(
                eq(SUPERVISOR_URL + "/events"), any(Map.class), eq(Void.class)))
                .thenThrow(new ResourceAccessException("Supervisor unavailable", new IOException("Connection refused")));
        when(restTemplate.postForObject(
                eq(SUPERVISOR_URL + "/events"), any(Map.class), eq(Void.class)))
                .thenThrow(new ResourceAccessException("Supervisor unavailable", new IOException("Connection refused")));

        assertDoesNotThrow(() -> service.sendEvent("HUNGRY"));
    }
}
