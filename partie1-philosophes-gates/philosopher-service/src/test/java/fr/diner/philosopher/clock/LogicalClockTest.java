package fr.diner.philosopher.clock;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class LogicalClockTest {

    @Test
    void commenceAZeroEtIncrementeDeUnParEvenement() {
        LogicalClock clock = new LogicalClock();
        assertThat(clock.current()).isZero();
        assertThat(clock.tick()).isEqualTo(1);
        assertThat(clock.tick()).isEqualTo(2);
        assertThat(clock.current()).isEqualTo(2);
    }

    @Test
    void receptionPrendLeMaximumPlusUn() {
        LogicalClock clock = new LogicalClock();
        clock.tick(); // 1
        assertThat(clock.onReceive(10)).isEqualTo(11);
        assertThat(clock.onReceive(3)).isEqualTo(12); // estampille reçue plus petite : max(12-1, 3) + 1
    }

    @Test
    void lesTicksConcurrentsProduisentDesEstampillesUniques() throws Exception {
        LogicalClock clock = new LogicalClock();
        int threads = 8;
        int ticksPerThread = 1_000;
        Set<Long> seen = ConcurrentHashMap.newKeySet();
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                go.await();
                for (int i = 0; i < ticksPerThread; i++) {
                    seen.add(clock.tick());
                }
                return null;
            });
        }
        go.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        assertThat(seen).hasSize(threads * ticksPerThread);
        assertThat(clock.current()).isEqualTo(threads * ticksPerThread);
    }
}
