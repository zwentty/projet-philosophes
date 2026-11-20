package fr.diner.supervisor;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ForkController {

    private final ForkService service;

    public ForkController(ForkService service) {
        this.service = service;
    }

    /** Un philosophe demande ses deux fourchettes. Réponse : true (obtenues) ou false (refusé). */
    @PostMapping("/forks/{philosopherId}/take")
    public boolean take(@PathVariable int philosopherId) {
        return service.take(philosopherId);
    }

    /** Un philosophe rend ses deux fourchettes. */
    @PostMapping("/forks/{philosopherId}/release")
    public void release(@PathVariable int philosopherId) {
        service.release(philosopherId);
    }

    /** Etat de toutes les fourchettes. */
    @GetMapping("/forks")
    public Map<Integer, Integer> forks() {
        return service.getForks();
    }
}
