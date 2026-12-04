package fr.diner.supervisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class MonitorServiceTest {

    @Test
    void historyIsReturnedInLogicalClockOrder() { //la méthode getHistory retourne les événements dans l'ordre de l'horloge logique même si les événements ont été ajoutés dans un ordre différent
        MonitorService service = new MonitorService();
        MonitorService.Event later = new MonitorService.Event(1, "DONE", 3);
        MonitorService.Event earlier = new MonitorService.Event(1, "HUNGRY", 1);
        MonitorService.Event middle = new MonitorService.Event(1, "EATING", 2);

        service.addEvent(later);
        service.addEvent(earlier);
        service.addEvent(middle);

        assertEquals(List.of(earlier, middle, later), service.getHistory(1));
    }

    @Test
    void currentStateComesFromTheLastEventAndDoneMeansThinking() { //la méthode getStates retourne l'état actuel du philosophe, qui est déterminé par le dernier événement enregistré. L'état "DONE" est interprété comme "THINKING"
        MonitorService service = new MonitorService();
        service.addEvent(new MonitorService.Event(1, "HUNGRY", 1));
        service.addEvent(new MonitorService.Event(1, "EATING", 2));
        service.addEvent(new MonitorService.Event(1, "DONE", 3));

        assertEquals(Map.of(1, PhilosopherState.THINKING), service.getStates());
    }

    @Test
    void historiesAndStatesAreIndependentPerPhilosopher() { //la méthode getHistory et getStates retourne les événements et l'état actuel de chaque philosophe indépendamment des autres
        MonitorService service = new MonitorService();
        service.addEvent(new MonitorService.Event(1, "EATING", 1));
        service.addEvent(new MonitorService.Event(2, "HUNGRY", 1));

        assertEquals(Map.of(1, PhilosopherState.EATING, 2, PhilosopherState.HUNGRY), service.getStates());
        assertEquals(1, service.getHistory(1).size());
        assertEquals(1, service.getHistory(2).size());
        assertEquals(List.of(), service.getHistory(3));
    }

    @Test
    void returnedHistoryIsACopy() { //la méthode getHistory retourne une copie de l'historique des événements, de sorte que les modifications apportées à la liste retournée n'affectent pas l'historique réel du philosophe
        MonitorService service = new MonitorService();
        service.addEvent(new MonitorService.Event(1, "HUNGRY", 1));

        List<MonitorService.Event> history = service.getHistory(1);
        history.clear();

        assertFalse(service.getHistory(1).isEmpty());
    }
}
