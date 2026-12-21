package edu.university.eventreg.session;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Many threads compete for a small number of seats at the same moment.
 * The capacity must never be exceeded.
 */
class SessionConcurrencyTest {

    private static final int CAPACITY = 10;
    private static final int PARTICIPANTS = 1000;

    @RepeatedTest(5)
    @DisplayName("1000 concurrent participants cannot exceed a capacity of 10")
    void concurrentReservationsNeverExceedCapacity() throws InterruptedException {
        Session session = new Session("S1", "Cloud Computing", CAPACITY);
        AtomicInteger successful = new AtomicInteger();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(32);

        for (int i = 0; i < PARTICIPANTS; i++) {
            pool.submit(() -> {
                startGate.await();          // all threads start together
                if (session.tryReserveSeat()) {
                    successful.incrementAndGet();
                }
                return null;
            });
        }
        startGate.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(CAPACITY, successful.get(), "exactly 10 participants should get a seat");
        assertEquals(0, session.getAvailableSeats());
    }
}
