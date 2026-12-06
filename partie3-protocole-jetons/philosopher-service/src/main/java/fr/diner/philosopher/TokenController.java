package fr.diner.philosopher;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import fr.diner.philosopher.Messages.Release;
import fr.diner.philosopher.Messages.Request;
import fr.diner.philosopher.Messages.Token;

/** Reçoit les messages des autres philosophes et expose l'état de ce philosophe. */
@RestController
public class TokenController {

    private final TokenProtocol protocol;
    private final Philosopher philosopher;

    public TokenController(TokenProtocol protocol, Philosopher philosopher) {
        this.protocol = protocol;
        this.philosopher = philosopher;
    }

    @PostMapping("/request")
    public void request(@RequestBody Request r) {
        protocol.onRequest(r);
    }

    @PostMapping("/token")
    public void token(@RequestBody Token t) {
        protocol.onToken(t);
    }

    @PostMapping("/release")
    public void release(@RequestBody Release r) {
        protocol.onRelease(r);
    }

    /** Etat du protocole + nombre de repas (pour vérifier l'équité). */
    @GetMapping("/state")
    public Map<String, Object> state() {
        Map<String, Object> s = protocol.state();
        s.put("repas", philosopher.meals());
        return s;
    }
}