package fr.diner.supervisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForkServiceTest {

    private ForkService service;

    @BeforeEach
    void setUp() {
        service = new ForkService(new SupervisorConfig(5));
    }

    @Test
    void startsWithEveryForkFree() { //toutes les fourchettes sont libres au départ
        assertEquals(Map.of(1, 0, 2, 0, 3, 0, 4, 0, 5, 0), service.getForks());
    }

    @Test
    void takeReservesBothAdjacentForks() { //la méthode take réserve les deux fourchettes adjacentes
        assertTrue(service.take(2));

        assertEquals(Map.of(1, 0, 2, 2, 3, 2, 4, 0, 5, 0), service.getForks());
    }

    @Test
    void refusesWhenOneRequiredForkIsAlreadyTaken() { //la méthode take refuse de réserver les fourchettes si l'une d'entre elles est déjà prise
        assertTrue(service.take(1));

        assertFalse(service.take(2));
        assertEquals(Map.of(1, 1, 2, 1, 3, 0, 4, 0, 5, 0), service.getForks());
    }

    @Test
    void lastPhilosopherUsesForksFiveAndOne() { //le dernier philosophe utilise les fourchettes 5 et 1
        assertTrue(service.take(5));

        assertEquals(Map.of(1, 5, 2, 0, 3, 0, 4, 0, 5, 5), service.getForks());
    }

    @Test
    void releaseFreesOnlyForksOwnedByThatPhilosopher() { //la méthode release libère uniquement les fourchettes possédées par le philosophe
        assertTrue(service.take(1));

        service.release(2);

        assertEquals(Map.of(1, 1, 2, 1, 3, 0, 4, 0, 5, 0), service.getForks());
        service.release(1);
        assertEquals(Map.of(1, 0, 2, 0, 3, 0, 4, 0, 5, 0), service.getForks());
    }

    @Test
    void returnedForksCanBeTakenAgain() {
        assertTrue(service.take(1));
        service.release(1);

        assertTrue(service.take(2));
    }
}
