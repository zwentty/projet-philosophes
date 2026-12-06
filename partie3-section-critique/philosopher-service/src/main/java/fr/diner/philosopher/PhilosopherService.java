package fr.diner.philosopher;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Un philosophe qui doit obtenir ses deux fourchettes auprès du superviseur avant de manger.
 * A chaque événement (HUNGRY, EATING, DONE), il prévient le superviseur.
 */
@Service
public class PhilosopherService {

    // Configuration : id du philosophe et adresse du superviseur
    private final PhilosopherConfig config;

    // Horloge logique locale : +1 à chaque événement envoyé
    private long clock = 0;

    // Outils : tirage des durées aléatoires et envoi des requêtes HTTP
    private final Random random = new Random();
    private final RestTemplate restTemplate;

    /** Spring donne automatiquement la configuration au service. */
    @Autowired
    public PhilosopherService(PhilosopherConfig config) {
        this(config, new RestTemplate());
    }

    PhilosopherService(PhilosopherConfig config, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
    }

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

    /** Avoir faim : il redemande ses deux fourchettes jusqu'à les obtenir, puis il mange. */
    private void hungry() {
        sendEvent("HUNGRY");
        while (!takeForks()) {
            pause(100, 500);   // fourchettes occupées : on réessaie un peu plus tard
        }
        eat();
    }

    /** Manger : pendant un temps aléatoire, puis il a fini et rend ses fourchettes. */
    private void eat() {
        sendEvent("EATING");
        pause(1000, 4000);
        sendEvent("DONE");
        releaseForks();
    }

    /** Demande les deux fourchettes au superviseur. Renvoie true s'il les a obtenues. */
    boolean takeForks() {
        try {
            String url = config.supervisorUrl() + "/forks/" + config.id() + "/take";
            Boolean ok = restTemplate.postForObject(url, null, Boolean.class);
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            System.out.println("Philosophe " + config.id() + " | superviseur injoignable");
            return false;
        }
    }

    /** Rend les deux fourchettes au superviseur. */
    void releaseForks() {
        try {
            String url = config.supervisorUrl() + "/forks/" + config.id() + "/release";
            restTemplate.postForObject(url, null, Void.class);
        } catch (Exception e) {
            System.out.println("Philosophe " + config.id() + " | superviseur injoignable");
        }
    }

    /** Avance l'horloge et envoie l'événement au superviseur. */
    void sendEvent(String type) {
        clock = clock + 1;
        System.out.println("Philosophe " + config.id() + " | H=" + clock + " | " + type);

        Map<String, Object> event = new HashMap<>();
        event.put("philosopherId", config.id());
        event.put("type", type);
        event.put("clock", clock);

        try {
            restTemplate.postForObject(config.supervisorUrl() + "/events", event, Void.class);
        } catch (Exception e) {
            System.out.println("Philosophe " + config.id() + " | superviseur injoignable");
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
