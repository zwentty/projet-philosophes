package fr.diner.philosopher;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/** Envoi HTTP, avec réessais si le philosophe destinataire n'est pas joignable. */
@Component
public class HttpTransport implements Transport {

    private final RestTemplate rest = new RestTemplate();
    private final PhilosopherConfig config;

    public HttpTransport(PhilosopherConfig config) {
        this.config = config;
    }

    @Override
    public void send(int to, String path, Object body, int maxTries) {
        String url = String.format(config.peerUrl(), to) + path;
        for (int i = 0; i < maxTries; i++) {
            try {
                rest.postForObject(url, body, Void.class);
                return;
            } catch (Exception e) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        System.out.println("P" + config.id() + " | P" + to + " injoignable sur " + path);
    }
}
