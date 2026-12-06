package fr.diner.philosopher;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /state : état du philosophe et nombre de repas (pour vérifier l'équité). */
@RestController
public class StateController {

    private final PhilosopherConfig config;
    private final Philosopher philosopher;

    public StateController(PhilosopherConfig config, Philosopher philosopher) {
        this.config = config;
        this.philosopher = philosopher;
    }

    @GetMapping("/state")
    public Map<String, Object> state() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("id", config.id());
        s.put("etat", philosopher.state());
        s.put("fourchettes", philosopher.myForks());
        s.put("repas", philosopher.meals());
        return s;
    }
}