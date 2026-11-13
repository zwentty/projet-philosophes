package fr.diner.philosopher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;

import fr.diner.philosopher.core.EventPublisher;
import fr.diner.philosopher.core.PhilosopherRunner;
import fr.diner.philosopher.model.EventType;
import fr.diner.philosopher.model.PhilosopherEvent;
import fr.diner.philosopher.model.PhilosopherStatus;

/**
 * Test d'intégration : contexte Spring complet, vrai serveur HTTP, durées très courtes.
 * Le moniteur est remplacé par un mock pour capturer les événements émis.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "philosopher.id=4",
        "philosopher.auto-start=false",
        "philosopher.think.min=5ms", "philosopher.think.max=10ms",
        "philosopher.hungry.min=1ms", "philosopher.hungry.max=2ms",
        "philosopher.eat.min=5ms", "philosopher.eat.max=10ms"
})
class PhilosopherApplicationTests {

    @Autowired
    TestRestTemplate http;

    @Autowired
    PhilosopherRunner runner;

    @MockBean
    EventPublisher publisher;

    @AfterEach
    void tearDown() {
        runner.stop();
    }

    @Test
    void laBoucleDeVieTourneEtEmetDesEvenementsCoherents() {
        PhilosopherStatus initial = http.getForObject("/api/philosopher", PhilosopherStatus.class);
        assertThat(initial.running()).isFalse();
        assertThat(initial.name()).isEqualTo("Philosophe-4");

        http.postForObject("/api/philosopher/start", null, PhilosopherStatus.class);

        await().atMost(Duration.ofSeconds(5)).until(
                () -> http.getForObject("/api/philosopher", PhilosopherStatus.class).mealsEaten() >= 3);

        PhilosopherStatus stopped = http.postForObject("/api/philosopher/stop", null, PhilosopherStatus.class);
        assertThat(stopped.running()).isFalse();

        ArgumentCaptor<PhilosopherEvent> captor = ArgumentCaptor.forClass(PhilosopherEvent.class);
        verify(publisher, atLeast(9)).publish(captor.capture());
        List<PhilosopherEvent> events = captor.getAllValues();

        // Estampilles strictement croissantes, sans trou, à partir de 1.
        for (int i = 0; i < events.size(); i++) {
            assertThat(events.get(i).logicalClock()).isEqualTo(i + 1);
            assertThat(events.get(i).philosopherId()).isEqualTo(4);
        }
        // Les types suivent le motif HUNGRY, EATING, DONE.
        EventType[] pattern = {EventType.HUNGRY, EventType.EATING, EventType.DONE};
        for (int i = 0; i < events.size(); i++) {
            assertThat(events.get(i).type()).isEqualTo(pattern[i % 3]);
        }
    }

    @Test
    void exposeLeHealthCheckActuator() {
        assertThat(http.getForObject("/actuator/health", String.class)).contains("UP");
    }
}
