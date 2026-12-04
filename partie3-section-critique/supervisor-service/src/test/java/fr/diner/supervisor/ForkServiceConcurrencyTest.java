package fr.diner.supervisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class ForkServiceConcurrencyTest {

    private static final int PHILOSOPHER_COUNT = 5;
    private static final int ROUNDS = 100;

    @Test
    void simultaneousRequestsNeverGiveTheSameForkToTwoPhilosophers() throws Exception {
        ForkService service = new ForkService(new SupervisorConfig(PHILOSOPHER_COUNT));
        ExecutorService workers = Executors.newFixedThreadPool(PHILOSOPHER_COUNT);

        try {
            for (int round = 0; round < ROUNDS; round++) {
                CountDownLatch ready = new CountDownLatch(PHILOSOPHER_COUNT);
                CountDownLatch start = new CountDownLatch(1);
                List<Future<Boolean>> requests = new ArrayList<>();

                for (int philosopherId = 1; philosopherId <= PHILOSOPHER_COUNT; philosopherId++) {
                    int id = philosopherId;
                    requests.add(workers.submit(() -> {
                        ready.countDown();
                        if (!start.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timed out waiting for the simultaneous start");
                        }
                        return service.take(id);
                    }));
                }

                assertTrue(ready.await(5, TimeUnit.SECONDS), "All philosophers should be ready");
                start.countDown();

                List<Integer> winners = new ArrayList<>();
                for (int index = 0; index < requests.size(); index++) {
                    if (requests.get(index).get(5, TimeUnit.SECONDS)) {
                        winners.add(index + 1);
                    }
                }

                // In a five-philosopher ring, at most two non-adjacent philosophers can eat.
                assertEquals(2, winners.size(), "Exactly two requests should be granted in round " + round);
                assertNoSharedForks(winners);

                for (int winner : winners) {
                    service.release(winner);
                }
            }
        } finally {
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS), "Worker threads should stop");
        }
    }

    private void assertNoSharedForks(List<Integer> philosopherIds) {
        for (int i = 0; i < philosopherIds.size(); i++) {
            for (int j = i + 1; j < philosopherIds.size(); j++) {
                int first = philosopherIds.get(i);
                int second = philosopherIds.get(j);
                assertTrue(!sharesFork(first, second),
                        "Philosophers " + first + " and " + second + " must not hold a shared fork");
            }
        }
    }

    private boolean sharesFork(int first, int second) {
        int firstRight = first % PHILOSOPHER_COUNT + 1;
        int secondRight = second % PHILOSOPHER_COUNT + 1;
        return first == second
                || first == secondRight
                || firstRight == second
                || firstRight == secondRight;
    }
}
