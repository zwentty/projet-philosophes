package fr.diner.supervisor;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Superviseur NAÏF (partie 2) : il gère uniquement l'état des fourchettes.
 *
 * Volontairement :
 *  - aucune vision globale : il ne sait pas quel philosophe a quelle autre fourchette,
 *    il ne décide pas qui peut manger ;
 *  - aucune synchronisation : "vérifier si libre" puis "attribuer" n'est pas atomique ;
 *  - aucune vérification à la libération : n'importe qui peut rendre n'importe quelle fourchette.
 *
 * Ces failles sont mises en évidence par les tests (src/test). Elles seront corrigées en partie 3.
 */
@Service
public class SupervisorService {

    /** Valeur de owner[] quand la fourchette est libre. */
    public static final int FREE = 0;

    // owner[f] = id du philosophe qui tient la fourchette f (1..N), FREE sinon.
    // Case 0 inutilisée pour garder des numéros de fourchette qui commencent à 1.
    private final int[] owner;

    // Pause entre la vérification et l'attribution (voir application.properties)
    private final long raceDelayMs;

    public SupervisorService(@Value("${supervisor.forks}") int forks,
                             @Value("${supervisor.race-delay-ms}") long raceDelayMs) {
        this.owner = new int[forks + 1];
        this.raceDelayMs = raceDelayMs;
    }

    public int forkCount() {
        return owner.length - 1;
    }

    /** La fourchette est-elle libre ? */
    public boolean isFree(int fork) {
        checkFork(fork);
        return owner[fork] == FREE;
    }

    /**
     * Donne la fourchette au philosophe si elle est libre.
     * FAILLE : entre le test et l'affectation, un autre thread peut faire la même chose.
     * Les deux reçoivent alors "true" et croient tenir la fourchette.
     */
    public boolean take(int fork, int philosopher) {
        checkFork(fork);
        if (owner[fork] == FREE) {
            pause(raceDelayMs);          // fenêtre de course élargie (0 par défaut)
            owner[fork] = philosopher;
            return true;
        }
        return false;
    }

    /**
     * Le philosophe rend la fourchette.
     * FAILLE : on ne vérifie pas qu'il la possède réellement.
     */
    public void release(int fork, int philosopher) {
        checkFork(fork);
        owner[fork] = FREE;
    }

    /** Propriétaire de chaque fourchette (0 = libre). */
    public Map<Integer, Integer> owners() {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (int f = 1; f < owner.length; f++) {
            result.put(f, owner[f]);
        }
        return result;
    }

    private void checkFork(int fork) {
        if (fork < 1 || fork >= owner.length) {
            throw new IllegalArgumentException("Fourchette inconnue : " + fork);
        }
    }

    private static void pause(long ms) {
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
