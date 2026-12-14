package com.carrental.service;

import com.carrental.domain.CarType;
import com.carrental.domain.Fleet;
import com.carrental.exception.NoAvailabilityException;
import com.carrental.repository.InMemoryReservationRepository;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that check-then-save is atomic: many threads racing for the same type and
 * period never book more cars than exist. Without the per-type lock this test fails
 * (several threads see the same free capacity and all save).
 */
class DefaultReservationServiceConcurrencyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 8, 0);
    private static final Clock FIXED = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final int THREADS = 50;

    @RepeatedTest(5)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void neverOverbooksUnderConcurrentRequests() throws Exception {
        int sedans = 5;
        InMemoryReservationRepository repository = new InMemoryReservationRepository();
        ReservationService service = new DefaultReservationService(
                new Fleet(Map.of(CarType.SEDAN, sedans, CarType.SUV, THREADS, CarType.VAN, 1)), repository, FIXED);

        List<Outcome> outcomes = race(THREADS, i -> () -> {
            // Same type, overlapping periods with different starts, so the max overlap check is exercised.
            service.reserve("customer-" + i, CarType.SEDAN, NOW.plusDays(1).plusHours(i % 5), 3);
            return null;
        });

        assertThat(outcomes).filteredOn(o -> o == Outcome.BOOKED).hasSize(sedans);
        assertThat(outcomes).filteredOn(o -> o == Outcome.NO_AVAILABILITY).hasSize(THREADS - sedans);
        assertThat(repository.findActiveByCarType(CarType.SEDAN)).hasSize(sedans);
    }

    private enum Outcome { BOOKED, NO_AVAILABILITY }

    private interface TaskFactory {
        Callable<Outcome> create(int index);
    }

    /** Starts all tasks at the same instant through a latch and collects how each ended. */
    private static List<Outcome> race(int threads, TaskFactory factory) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Outcome> task = factory.create(i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    try {
                        Outcome result = task.call();
                        return result == null ? Outcome.BOOKED : result;
                    } catch (NoAvailabilityException e) {
                        return Outcome.NO_AVAILABILITY;
                    }
                }));
            }
            ready.await();
            go.countDown();

            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> future : futures) {
                try {
                    outcomes.add(future.get());
                } catch (ExecutionException e) {
                    throw new AssertionError("Unexpected failure in worker", e.getCause());
                }
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }
}
