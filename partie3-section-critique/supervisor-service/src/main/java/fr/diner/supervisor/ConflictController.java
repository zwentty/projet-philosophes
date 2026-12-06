package fr.diner.supervisor;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partie 3.1 : nombre de conflits détectés (existe seulement en mode sans verrou). */
@RestController
@ConditionalOnProperty(name = "supervisor.lock", havingValue = "false")
public class ConflictController {

    private final UnsafeForkService service;

    public ConflictController(UnsafeForkService service) {
        this.service = service;
    }

    @GetMapping("/forks/conflicts")
    public int conflicts() {
        return service.getConflicts();
    }
}