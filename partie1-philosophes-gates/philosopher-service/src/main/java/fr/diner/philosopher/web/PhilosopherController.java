package fr.diner.philosopher.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.diner.philosopher.core.Philosopher;
import fr.diner.philosopher.core.PhilosopherRunner;
import fr.diner.philosopher.model.PhilosopherStatus;

/** API d'observation et de pilotage d'un philosophe. */
@RestController
@RequestMapping("/api/philosopher")
public class PhilosopherController {

    private final Philosopher philosopher;
    private final PhilosopherRunner runner;

    public PhilosopherController(Philosopher philosopher, PhilosopherRunner runner) {
        this.philosopher = philosopher;
        this.runner = runner;
    }

    @GetMapping
    public PhilosopherStatus status() {
        return philosopher.status(runner.isRunning());
    }

    @PostMapping("/start")
    public PhilosopherStatus start() {
        runner.start();
        return status();
    }

    @PostMapping("/stop")
    public PhilosopherStatus stop() {
        runner.stop();
        return status();
    }
}
