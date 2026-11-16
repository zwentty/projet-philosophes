package fr.diner.philosopher;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Un philosophe "gâté" : il n'y a pas de fourchettes, il mange dès qu'il a faim.
 * A chaque événement (HUNGRY, EATING, DONE), il prévient le moniteur.
 */
@Service
public class PhilosopherService {

    // Configuration : variables d'environnement définies dans docker-compose.yml
    private final int id = Integer.parseInt(System.getenv("PHILOSOPHER_ID"));
    private final String monitorUrl = System.getenv("MONITOR_URL");

    // Horloge logique locale : +1 à chaque événement envoyé
    private long clock = 0;

    // Outils : tirage des durées aléatoires et envoi des requêtes HTTP
    private final Random random = new Random();
    private final RestTemplate restTemplate = new RestTemplate();

    /** Boucle infinie : Penser -> Avoir faim -> Manger -> Penser. */
    public void live() {
        while (true) {
            think();
            hungry();
        }
    }

    /** Penser : le philosophe réfléchit pendant un temps aléatoire. */
    private void think() {
        pause(2000, 6000);
    }

    /** Avoir faim : pas de fourchette dans la partie 1, il mange tout de suite. */
    private void hungry() {
        sendEvent("HUNGRY");
        eat();
    }

    /** Manger : pendant un temps aléatoire, puis il a fini. */
    private void eat() {
        sendEvent("EATING");
        pause(1000, 4000);
        sendEvent("DONE");
    }

    /** Avance l'horloge et envoie l'événement au moniteur. */
    private void sendEvent(String type) {
        clock = clock + 1;
        System.out.println("Philosophe " + id + " | H=" + clock + " | " + type);

        Map<String, Object> event = new HashMap<>();
        event.put("philosopherId", id);
        event.put("type", type);
        event.put("clock", clock);

        try {
            restTemplate.postForObject(monitorUrl + "/events", event, Void.class);
        } catch (Exception e) {
            System.out.println("Philosophe " + id + " | moniteur injoignable");
        }
    }

    /** Attend une durée aléatoire entre min et max millisecondes. */
    private void pause(int min, int max) {
        try {
            Thread.sleep(random.nextInt(min, max));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
