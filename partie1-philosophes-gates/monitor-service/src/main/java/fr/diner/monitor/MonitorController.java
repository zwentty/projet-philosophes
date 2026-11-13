package fr.diner.monitor;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MonitorController {

    private final MonitorService service;

    public MonitorController(MonitorService service) {
        this.service = service;
    }

    /** Reçoit un événement HUNGRY, EATING ou DONE d'un philosophe. */
    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public void receive(@RequestBody MonitorService.Event event) {
        service.record(event);
    }

    /** État courant de chaque philosophe. */
    @GetMapping("/philosophers")
    public List<MonitorService.Philosopher> philosophers() {
        return service.philosophers();
    }

    /** Historique d'un philosophe, trié par horloge logique. */
    @GetMapping("/philosophers/{id}/events")
    public List<MonitorService.Event> history(@PathVariable int id) {
        return service.history(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
