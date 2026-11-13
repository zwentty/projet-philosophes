package fr.diner.monitor.model;

import java.time.Instant;
import java.util.List;

/** Chronogramme des états de chaque philosophe sur une fenêtre de temps [from, to]. */
public record Timeline(Instant from, Instant to, List<Row> rows) {

    public record Row(int id, String name, List<Segment> segments) {
    }

    public record Segment(PhilosopherState state, Instant start, Instant end, long clock) {
    }
}
