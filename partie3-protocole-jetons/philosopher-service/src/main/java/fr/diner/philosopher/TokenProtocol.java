package fr.diner.philosopher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import fr.diner.philosopher.Messages.Release;
import fr.diner.philosopher.Messages.Request;
import fr.diner.philosopher.Messages.Token;

/**
 * Protocole distribué par jetons (partie 3.3).
 *
 * - Un jeton par fourchette ; au départ, Pi détient le jeton de Fi.
 * - Un philosophe affamé diffuse une demande horodatée (horloge de Lamport) à tous.
 * - Chacun mémorise les demandes dans une file triée par (horodatage, id).
 * - Règle centrale : un détenteur qui ne mange pas donne son jeton à la demande
 *   LA PLUS ANCIENNE qui en a besoin. -> pas d'interblocage, pas de famine (FIFO).
 * - Règle importante : on ne fait JAMAIS d'appel réseau en tenant le verrou.
 */
@Service
public class TokenProtocol {

    private static final long RETRY_MS = 5000;

    private final int me;
    private final int n;
    private final Transport transport;

    private long clock = 0;                                          // horloge de Lamport
    private final Map<Integer, Long> held = new HashMap<>();         // fourchette -> version du jeton détenu
    private final Map<Integer, Long> lastVersion = new HashMap<>();  // dernière version vue (anti-doublon)
    private final Map<Integer, Long> released = new HashMap<>();     // philosophe -> dernier ts libéré
    private final TreeSet<Request> queue = new TreeSet<>(            // demandes en attente, triées (ts, id)
            Comparator.comparingLong(Request::ts).thenComparingInt(Request::from));
    private Request mine;      // ma demande en cours (null si je n'ai pas faim)
    private boolean eating;

    public TokenProtocol(PhilosopherConfig config, Transport transport) {
        this.me = config.id();
        this.n = config.count();
        this.transport = transport;
        held.put(me, 0L);          // au départ, Pi gère Fi
        lastVersion.put(me, 0L);
    }

    /** Règle d'attribution des deux fourchettes : connue de tous. N'importe quelle paire fonctionne. */
    public static int[] forksOf(int i, int n) {
        return new int[] { i, i % n + 1 };
    }

    // ===================== côté philosophe =====================

    /** Bloque jusqu'à détenir les deux jetons. */
    public void acquire() throws InterruptedException {
        Request r;
        List<Runnable> out;
        synchronized (this) {
            clock++;
            int[] f = forksOf(me, n);
            r = new Request(me, clock, f[0], f[1]);
            mine = r;
            queue.add(r);
            log("HUNGRY, diffuse sa demande ts=" + r.ts() + " pour F" + f[0] + " et F" + f[1]);
            out = transfers();     // un plus ancien veut peut-être un jeton que je détiens
        }
        broadcast("/request", r);
        out.forEach(Runnable::run);

        while (true) {
            synchronized (this) {
                if (hasBoth()) {
                    eating = true;
                    return;
                }
                wait(RETRY_MS);
                if (hasBoth()) {
                    eating = true;
                    return;
                }
            }
            log("délai dépassé, retransmission de la demande ts=" + r.ts());
            broadcast("/request", r);   // même ts -> les autres la dédoublonnent
        }
    }

    /** Fin du repas : on diffuse RELEASE, puis on transmet les jetons réclamés. */
    public void release() {
        Release rel;
        List<Runnable> out;
        synchronized (this) {
            eating = false;
            clock++;
            rel = new Release(me, mine.ts(), clock);
            queue.remove(mine);
            released.put(me, mine.ts());
            mine = null;
            out = transfers();
        }
        broadcast("/release", rel);   // d'abord RELEASE, pour qu'on ne me renvoie pas le jeton
        out.forEach(Runnable::run);   // puis les jetons partent vers les demandes les plus anciennes
    }

    // ===================== réception des messages =====================

    public void onRequest(Request r) {
        List<Runnable> out;
        synchronized (this) {
            clock = Math.max(clock, r.ts()) + 1;
            if (r.ts() > released.getOrDefault(r.from(), -1L)) {
                queue.add(r);      // TreeSet : une demande retransmise (même ts) n'est pas ajoutée deux fois
            }
            out = transfers();
        }
        out.forEach(Runnable::run);
    }

    public void onToken(Token t) {
        List<Runnable> out;
        synchronized (this) {
            clock = Math.max(clock, t.clock()) + 1;
            if (t.version() <= lastVersion.getOrDefault(t.fork(), -1L)) {
                return;            // jeton déjà reçu (retransmission) : on l'ignore
            }
            lastVersion.put(t.fork(), t.version());
            held.put(t.fork(), t.version());
            log("reçoit F" + t.fork() + " (v" + t.version() + ") de P" + t.from());
            out = transfers();     // si un plus ancien la veut, je la cède
            notifyAll();           // réveille acquire()
        }
        out.forEach(Runnable::run);
    }

    public void onRelease(Release r) {
        List<Runnable> out;
        synchronized (this) {
            clock = Math.max(clock, r.clock()) + 1;
            released.merge(r.from(), r.ts(), Math::max);
            queue.removeIf(q -> q.from() == r.from() && q.ts() <= r.ts());
            out = transfers();
        }
        out.forEach(Runnable::run);
    }

    // ===================== cœur du protocole =====================

    /**
     * Appelée SOUS verrou. Pour chaque jeton détenu : s'il existe une demande plus ancienne
     * que la mienne qui en a besoin, on le lui donne. Renvoie les envois à faire APRÈS le verrou.
     */
    private List<Runnable> transfers() {
        List<Runnable> out = new ArrayList<>();
        if (eating) {
            return out;            // on ne lâche rien pendant le repas
        }
        for (Integer f : new ArrayList<>(held.keySet())) {
            Request oldest = queue.stream()
                    .filter(q -> q.forkA() == f || q.forkB() == f)
                    .findFirst()   // la file est triée : le premier est le plus ancien
                    .orElse(null);
            if (oldest == null || oldest.from() == me) {
                continue;          // personne ne la veut, ou c'est moi le plus ancien : je garde
            }
            long v = held.remove(f) + 1;
            lastVersion.put(f, v);
            clock++;
            Token t = new Token(f, v, me, clock);
            int to = oldest.from();
            log("cède F" + f + " (v" + v + ") à P" + to);
            out.add(() -> transport.send(to, "/token", t, Integer.MAX_VALUE)); // un jeton ne doit pas se perdre
        }
        return out;
    }

    private boolean hasBoth() {
        return mine != null && held.containsKey(mine.forkA()) && held.containsKey(mine.forkB());
    }

    private void broadcast(String path, Object body) {
        for (int p = 1; p <= n; p++) {
            if (p != me) {
                transport.send(p, path, body, 3);
            }
        }
    }

    private void log(String msg) {
        System.out.println("P" + me + " | H=" + clock + " | " + msg);
    }

    /** Etat lisible, pour GET /state. */
    public synchronized Map<String, Object> state() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("id", me);
        s.put("clock", clock);
        s.put("eating", eating);
        s.put("hungry", mine != null);
        s.put("jetonsDetenus", new TreeSet<>(held.keySet()));
        s.put("fileDAttente", queue.stream().map(q -> "P" + q.from() + "@" + q.ts()).toList());
        return s;
    }
}