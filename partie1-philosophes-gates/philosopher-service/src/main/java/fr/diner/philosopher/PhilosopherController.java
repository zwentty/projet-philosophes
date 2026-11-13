package fr.diner.philosopher;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PhilosopherController {

    private final PhilosopherService service;

    public PhilosopherController(PhilosopherService service) {
        this.service = service;
    }

    /** GET /api/philosopher : état actuel du philosophe. */
    @GetMapping("/api/philosopher")
    public Map<String, Object> status() {
        return service.getStatus();
    }
}
