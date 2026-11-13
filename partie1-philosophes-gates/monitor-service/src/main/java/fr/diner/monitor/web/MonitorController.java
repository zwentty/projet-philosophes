package fr.diner.monitor.web;

import java.time.Duration;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import fr.diner.monitor.model.MonitorStats;
import fr.diner.monitor.model.PhilosopherEvent;
import fr.diner.monitor.model.PhilosopherSnapshot;
import fr.diner.monitor.model.ReceivedEvent;
import fr.diner.monitor.model.RecordResult;
import fr.diner.monitor.model.Timeline;
import fr.diner.monitor.store.EventStore;

/** API REST du moniteur (utilisée par les philosophes et par le tableau de bord). */
@RestController
@RequestMapping("/api")
public class MonitorController {

    private final EventStore store;

    public MonitorController(EventStore store) {
        this.store = store;
    }

    /** Réception d'un événement. 201 si nouveau, 200 si doublon / obsolète (requête idempotente). */
    @PostMapping("/events")
    public ResponseEntity<RecordResponse> receive(@RequestBody PhilosopherEvent event) {
        RecordResult result = store.record(event);
        HttpStatus status = switch (result) {
            case ACCEPTED, ACCEPTED_LATE -> HttpStatus.CREATED;
            case DUPLICATE, STALE -> HttpStatus.OK;
        };
        return ResponseEntity.status(status).body(new RecordResponse(result));
    }

    public record RecordResponse(RecordResult result) {
    }

    /** Journal global : derniers événements reçus, du plus récent au plus ancien. */
    @GetMapping("/events")
    public List<ReceivedEvent> recent(@RequestParam(defaultValue = "50") int limit) {
        return store.recent(clamp(limit, 1, 500));
    }

    @DeleteMapping("/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset() {
        store.reset();
    }

    @GetMapping("/philosophers")
    public List<PhilosopherSnapshot> philosophers() {
        return store.snapshots();
    }

    @GetMapping("/philosophers/{id}")
    public PhilosopherSnapshot philosopher(@PathVariable int id) {
        return store.snapshot(id).orElseThrow(() -> notFound(id));
    }

    /** Historique reconstruit d'un philosophe, trié par horloge logique. */
    @GetMapping("/philosophers/{id}/events")
    public List<ReceivedEvent> history(@PathVariable int id, @RequestParam(defaultValue = "100") int limit) {
        return store.history(id, clamp(limit, 1, 5_000)).orElseThrow(() -> notFound(id));
    }

    @GetMapping("/stats")
    public MonitorStats stats() {
        return store.stats();
    }

    @GetMapping("/timeline")
    public Timeline timeline(@RequestParam(defaultValue = "60") int seconds) {
        return store.timeline(Duration.ofSeconds(clamp(seconds, 5, 600)));
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    public ProblemDetail badRequest(Exception e) {
        String detail = e instanceof HttpMessageNotReadableException ? "Corps JSON invalide" : e.getMessage();
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    private static ResponseStatusException notFound(int id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Philosophe inconnu : " + id);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
