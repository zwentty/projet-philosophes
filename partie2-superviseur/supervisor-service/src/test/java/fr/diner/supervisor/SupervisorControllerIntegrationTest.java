package fr.diner.supervisor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

/**
 * Test d'intégration : le superviseur démarre vraiment (port aléatoire)
 * et on l'interroge en HTTP, comme le ferait un philosophe.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)   // état neuf à chaque test
class SupervisorControllerIntegrationTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void cyclePrendreRendreEnHttp() {
        assertThat(http.getForObject("/forks/1", Boolean.class)).isTrue();

        assertThat(http.postForObject("/forks/1/take?philosopher=1", null, Boolean.class)).isTrue();
        assertThat(http.getForObject("/forks/1", Boolean.class)).isFalse();
        assertThat(http.postForObject("/forks/1/take?philosopher=2", null, Boolean.class)).isFalse();

        http.postForObject("/forks/1/release?philosopher=1", null, Void.class);
        assertThat(http.getForObject("/forks/1", Boolean.class)).isTrue();
    }

    @Test
    void etatDesFourchettes() {
        http.postForObject("/forks/3/take?philosopher=2", null, Boolean.class);

        @SuppressWarnings("unchecked")
        Map<String, Integer> owners = http.getForObject("/forks", Map.class);
        assertThat(owners).hasSize(5).containsEntry("3", 2).containsEntry("1", 0);
    }

    @Test
    void fourchetteInconnueDonne400() {
        ResponseEntity<String> r = http.postForEntity("/forks/42/take?philosopher=1", null, String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    /** FAILLE visible en HTTP : P3 rend la fourchette de P1. */
    @Test
    void faille_releaseParUnAutrePhilosopheAccepte() {
        http.postForObject("/forks/1/take?philosopher=1", null, Boolean.class);
        ResponseEntity<Void> r = http.postForEntity("/forks/1/release?philosopher=3", null, Void.class);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForObject("/forks/1", Boolean.class)).isTrue();
    }
}
