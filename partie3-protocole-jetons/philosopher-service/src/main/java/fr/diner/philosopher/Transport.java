package fr.diner.philosopher;

/** Envoie un message à un autre philosophe. En vrai : HTTP. Dans les tests : appel direct en mémoire. */
public interface Transport {

    void send(int to, String path, Object body, int maxTries);
}
