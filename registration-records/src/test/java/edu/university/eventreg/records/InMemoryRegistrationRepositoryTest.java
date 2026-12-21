package edu.university.eventreg.records;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRegistrationRepositoryTest {

    private static final Instant T0 = Instant.parse("2026-12-21T09:00:00Z");

    private RegistrationRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRegistrationRepository();
    }

    private static RegistrationRecord record(String participantId, String sessionId, Instant at) {
        return RegistrationRecord.create(participantId, "Name of " + participantId, sessionId, at);
    }

    @Test
    @DisplayName("A valid registration is saved and can be found")
    void validRegistrationIsSaved() {
        assertTrue(repository.saveIfAbsent(record("P1", "S1", T0)));

        assertTrue(repository.exists("P1", "S1"));
        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("The same participant cannot be registered twice for one session")
    void duplicateRegistrationIsRejected() {
        repository.saveIfAbsent(record("P1", "S1", T0));

        assertFalse(repository.saveIfAbsent(record("P1", "S1", T0.plusSeconds(5))));
        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("One participant may register for several different sessions")
    void sameParticipantDifferentSessionsAllowed() {
        assertTrue(repository.saveIfAbsent(record("P1", "S1", T0)));
        assertTrue(repository.saveIfAbsent(record("P1", "S2", T0)));

        assertEquals(2, repository.findByParticipant("P1").size());
    }

    @Test
    @DisplayName("Records for a session are returned oldest first")
    void findBySessionReturnsOldestFirst() {
        repository.saveIfAbsent(record("P2", "S1", T0.plusSeconds(10)));
        repository.saveIfAbsent(record("P1", "S1", T0));
        repository.saveIfAbsent(record("P3", "S2", T0));

        List<RegistrationRecord> s1 = repository.findBySession("S1");

        assertEquals(List.of("P1", "P2"), s1.stream().map(RegistrationRecord::participantId).toList());
    }

    @Test
    @DisplayName("A removed registration no longer exists")
    void removeDeletesRegistration() {
        repository.saveIfAbsent(record("P1", "S1", T0));

        assertTrue(repository.remove("P1", "S1"));
        assertFalse(repository.exists("P1", "S1"));
        assertFalse(repository.remove("P1", "S1"));
    }

    @Test
    @DisplayName("Concurrent duplicate submissions store exactly one record")
    void concurrentDuplicatesStoreOnlyOne() throws InterruptedException {
        AtomicInteger saved = new AtomicInteger();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(16);

        for (int i = 0; i < 200; i++) {
            pool.submit(() -> {
                startGate.await();
                if (repository.saveIfAbsent(record("P1", "S1", T0))) {
                    saved.incrementAndGet();
                }
                return null;
            });
        }
        startGate.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1, saved.get());
        assertEquals(1, repository.count());
    }
}
