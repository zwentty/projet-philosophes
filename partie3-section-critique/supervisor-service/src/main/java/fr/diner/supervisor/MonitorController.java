package fr.diner.supervisor;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MonitorController {

    private final MonitorService service;

    public MonitorController(MonitorService service) {
        this.service = service;
    }

    /** Un philosophe envoie un événement. */
    @PostMapping("/events")
    public void receive(@RequestBody MonitorService.Event event) {
        service.addEvent(event);
    }

    /** Etat actuel de tous les philosophes. */
    @GetMapping("/philosophers")
    public Map<Integer, PhilosopherState> states() {
        return service.getStates();
    }

    /** Historique d'un philosophe. */
    @GetMapping("/philosophers/{id}")
    public List<MonitorService.Event> history(@PathVariable int id) {
        return service.getHistory(id);
    }
}
