package fr.diner.philosopher;

/** Les trois messages du protocole, échangés en HTTP (JSON) entre philosophes. */
public final class Messages {

    private Messages() {
    }

    /** "J'ai faim" : diffusée à tous. ts = horodatage de Lamport de la demande. */
    public record Request(int from, long ts, int forkA, int forkB) {
    }

    /** Le jeton d'une fourchette. version augmente à chaque transfert (sert à ignorer les doublons). */
    public record Token(int fork, long version, int from, long clock) {
    }

    /** "J'ai fini de manger" : diffusée à tous, pour retirer ma demande des files d'attente. */
    public record Release(int from, long ts, long clock) {
    }
}