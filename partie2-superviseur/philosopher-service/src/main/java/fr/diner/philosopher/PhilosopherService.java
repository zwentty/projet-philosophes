package fr.diner.philosopher;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Philosophe de la partie 2 : pour manger, il lui faut F_i et F_{i+1}.
 * Il les demande UNE PAR UNE au superviseur :
 *   1. "F_i est-elle libre ?"  -> si oui, il la prend (sinon il réessaie plus tard)
 *   2. "F_{i+1} est-elle libre ?" -> idem
 *   3. il mange, puis rend les deux fourchettes.
 * Version naïve : il attend la 2e fourchette sans jamais lâcher la 1re (risque d'interblocage).
 */
@Service
public class PhilosopherService {

    // Délai entre deux tentatives quand une fourchette est occupée
    private static final int RETRY_MS = 200;

    private final PhilosopherConfig config;

    // Horloge logique locale : +1 à chaque événement envoyé
    private long clock = 0;

    private final Random random = new Random();
    private final RestTemplate restTemplate = new RestTemplate();

    public PhilosopherService(PhilosopherConfig config) {
        this.config = config;
    }

    /** Boucle infinie : Penser -> Avoir faim -> Manger -> Penser. */
    public void live() {
        while (true) {
            think();
            hungry();
        }
    }

    private void think() {
        pause(config.thinkMinMs(), config.thinkMaxMs());
    }

    /** Avoir faim : obtenir les deux fourchettes, l'une après l'autre. */
    private void hungry() {
        sendEvent("HUNGRY", null);

        takeFork(config.leftFork());
        pause(config.forkDelayMs(), config.forkDelayMs());
        takeFork(config.rightFork());

        eat();
    }

    private void eat() {
        sendEvent("EATING", null);
        pause(config.eatMinMs(), config.eatMaxMs());
        sendEvent("DONE", null);

        releaseFork(config.leftFork());
        releaseFork(config.rightFork());
    }

    /** Demande la fourchette jusqu'à l'obtenir (attente active, sans limite). */
    private void takeFork(int fork) {
        while (true) {
            if (isFree(fork) && take(fork)) {
                sendEvent("FORK_TAKEN", fork);
                return;
            }
            pause(RETRY_MS, RETRY_MS);
        }
    }

    // ---------- Appels HTTP au superviseur ----------

    private boolean isFree(int fork) {
        try {
            Boolean free = restTemplate.getForObject(
                    config.supervisorUrl() + "/forks/" + fork, Boolean.class);
            return Boolean.TRUE.equals(free);
        } catch (Exception e) {
            log("superviseur injoignable");
            return false;
        }
    }

    private boolean take(int fork) {
        try {
            Boolean ok = restTemplate.postForObject(
                    config.supervisorUrl() + "/forks/" + fork + "/take?philosopher=" + config.id(),
                    null, Boolean.class);
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            log("superviseur injoignable");
            return false;
        }
    }

    private void releaseFork(int fork) {
        try {
            restTemplate.postForObject(
                    config.supervisorUrl() + "/forks/" + fork + "/release?philosopher=" + config.id(),
                    null, Void.class);
            sendEvent("FORK_RELEASED", fork);
        } catch (Exception e) {
            // Faille : si la libération échoue, la fourchette reste prise pour toujours.
            log("impossible de rendre F" + fork);
        }
    }

    // ---------- Moniteur ----------

    /** Avance l'horloge et envoie l'événement au moniteur (fork = null si non concerné). */
    private void sendEvent(String type, Integer fork) {
        clock = clock + 1;
        log("H=" + clock + " | " + type + (fork == null ? "" : " F" + fork));

        Map<String, Object> event = new HashMap<>();
        event.put("philosopherId", config.id());
        event.put("type", type);
        event.put("clock", clock);
        event.put("fork", fork);

        try {
            restTemplate.postForObject(config.monitorUrl() + "/events", event, Void.class);
        } catch (Exception e) {
            log("moniteur injoignable");
        }
    }

    private void log(String message) {
        System.out.println("Philosophe " + config.id() + " | " + message);
    }

    /** Attend une durée aléatoire entre min et max millisecondes. */
    private void pause(int min, int max) {
        int ms = (max > min) ? random.nextInt(min, max) : min;
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
