package fr.diner.supervisor;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API du superviseur :
 *   GET  /forks                                -> propriétaire de chaque fourchette (0 = libre)
 *   GET  /forks/{id}                           -> true si la fourchette est libre
 *   POST /forks/{id}/take?philosopher={p}      -> true si la fourchette a été attribuée
 *   POST /forks/{id}/release?philosopher={p}   -> rend la fourchette
 */
@RestController
public class SupervisorController {

    private final SupervisorService service;

    public SupervisorController(SupervisorService service) {
        this.service = service;
    }

    @GetMapping("/forks")
    public Map<Integer, Integer> forks() {
        return service.owners();
    }

    @GetMapping("/forks/{id}")
    public boolean isFree(@PathVariable int id) {
        return service.isFree(id);
    }

    @PostMapping("/forks/{id}/take")
    public boolean take(@PathVariable int id, @RequestParam int philosopher) {
        boolean ok = service.take(id, philosopher);
        System.out.println("Superviseur | P" + philosopher + " prend F" + id + " -> " + (ok ? "OK" : "refusé"));
        return ok;
    }

    @PostMapping("/forks/{id}/release")
    public void release(@PathVariable int id, @RequestParam int philosopher) {
        service.release(id, philosopher);
        System.out.println("Superviseur | P" + philosopher + " rend F" + id);
    }

    /** Numéro de fourchette inexistant -> 400 au lieu de 500. */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badFork(IllegalArgumentException e) {
        return e.getMessage();
    }
}
