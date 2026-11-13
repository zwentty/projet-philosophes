package fr.diner.philosopher;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;

/**
 * Un philosophe "gâté" : il n'y a pas de fourchettes, il mange dès qu'il a faim.
 * A chaque changement d'état, il prévient le moniteur.
 */
@Service
public class PhilosopherService {

    // ---------- Configuration ----------

    private final int id;
    private final String name;
    private final String monitorUrl;

    // ---------- Etat du philosophe ----------
    // "volatile" : ces variables sont modifiées par le thread du philosophe
    // et lues par un autre thread (celui qui répond aux requêtes HTTP).

    private volatile PhilosopherState state = PhilosopherState.THINKING;
    private volatile long clock = 0;   // horloge logique : +1 à chaque événement
    private volatile int meals = 0;    // nombre de repas terminés

    private final Random random = new Random();
    private final RestTemplate restTemplate = new RestTemplate();

    /** Spring appelle ce constructeur en lui donnant les valeurs de application.yml. */
    public PhilosopherService(@Value("${philosopher.id}") int id,
                              @Value("${philosopher.name}") String name,
                              @Value("${philosopher.monitor-url}") String monitorUrl) {
        this.id = id;
        this.monitorUrl = monitorUrl;
        if (name.isEmpty()) {
            this.name = "Philosophe-" + id;
        } else {
            this.name = name;
        }
    }

    /** Appelée automatiquement par Spring au démarrage. */
    @PostConstruct
    public void start() {
        // La boucle de vie tourne dans un thread à part,
        // sinon elle bloquerait le démarrage de l'application.
        Thread thread = new Thread(() -> live());
        thread.setDaemon(true);   // le thread s'arrête quand l'application s'arrête
        thread.start();
    }

    /** Boucle infinie : Penser -> Avoir faim -> Manger -> Penser. */
    private void live() {
        while (true) {
            // 1. Penser
            state = PhilosopherState.THINKING;
            pause(2000, 6000);

            // 2. Avoir faim
            state = PhilosopherState.HUNGRY;
            sendEvent("HUNGRY");
            pause(200, 800);

            // 3. Manger
            state = PhilosopherState.EATING;
            sendEvent("EATING");
            pause(1000, 4000);

            // 4. Fin du repas, on retourne penser
            meals = meals + 1;
            state = PhilosopherState.THINKING;
            sendEvent("DONE");
        }
    }

    /** Avance l'horloge et envoie l'événement au moniteur. */
    private void sendEvent(String type) {
        clock = clock + 1;
        System.out.println(name + " | H=" + clock + " | " + type);

        Map<String, Object> event = new HashMap<>();
        event.put("philosopherId", id);
        event.put("name", name);
        event.put("type", type);
        event.put("clock", clock);

        try {
            restTemplate.postForObject(monitorUrl + "/api/events", event, Void.class);
        } catch (Exception e) {
            // Le moniteur ne répond pas : tant pis, le philosophe continue sa vie.
            System.out.println(name + " | moniteur injoignable, événement H=" + clock + " perdu");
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

    /** Etat actuel du philosophe, renvoyé par le contrôleur. */
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("id", id);
        status.put("name", name);
        status.put("state", state);
        status.put("clock", clock);
        status.put("meals", meals);
        return status;
    }
}
