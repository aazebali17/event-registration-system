package edu.university.eventreg.registration;

import edu.university.eventreg.records.InMemoryRegistrationRepository;
import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.session.InMemorySessionManager;
import edu.university.eventreg.session.Session;
import edu.university.eventreg.session.SessionManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RegistrationQueueProcessor (producer-consumer)")
class RegistrationQueueProcessorTest {

    private static Participant participant(int i) {
        return new Participant("P" + i, "Participant " + i, "p" + i + "@uni.edu");
    }

    @Test
    @DisplayName("4 producer threads x 250 requests, 4 consumers, 100 seats: exactly 100 confirmed")
    void multipleProducersAndConsumersRespectCapacity() throws Exception {
        SessionManager sessions = new InMemorySessionManager();
        sessions.addSession(new Session("AI", "Applied AI", 100));
        RegistrationRepository repository = new InMemoryRegistrationRepository();
        RegistrationService service = new RegistrationService(sessions, repository, Clock.systemUTC());
        List<CompletableFuture<RegistrationResult>> futures = new CopyOnWriteArrayList<>();

        try (RegistrationQueueProcessor processor = new RegistrationQueueProcessor(service, 50, 4)) {
            ExecutorService producers = Executors.newFixedThreadPool(4);
            for (int p = 0; p < 4; p++) {
                int offset = p * 250;
                producers.submit(() -> {
                    for (int i = 1; i <= 250; i++) {
                        futures.add(processor.submit(new RegistrationRequest(participant(offset + i), "AI")));
                    }
                    return null;
                });
            }
            producers.shutdown();
            assertTrue(producers.awaitTermination(10, TimeUnit.SECONDS));

            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).get(10, TimeUnit.SECONDS);
            assertEquals(1000, processor.getProcessedCount());
        }

        RegistrationSummary summary = RegistrationSummary.of(futures.stream().map(CompletableFuture::join).toList());
        assertEquals(1000, summary.total());
        assertEquals(100, summary.count(RegistrationStatus.CONFIRMED));
        assertEquals(900, summary.count(RegistrationStatus.SESSION_FULL));
        assertEquals(100, repository.count());
    }

    @Test
    @DisplayName("A full queue makes producers wait (back-pressure)")
    void fullQueueBlocksProducer() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        Set<String> consumerThreads = ConcurrentHashMap.newKeySet();
        SessionManager slow = new SlowSessionManager(release, consumerThreads);
        RegistrationService service = new RegistrationService(slow, new InMemoryRegistrationRepository(), Clock.systemUTC());

        try (RegistrationQueueProcessor processor = new RegistrationQueueProcessor(service, 2, 1)) {
            processor.submit(new RegistrationRequest(participant(1), "AI"));   // taken by the consumer, which blocks
            waitUntil(() -> processor.getQueueSize() == 0);
            processor.submit(new RegistrationRequest(participant(2), "AI"));   // queue: 1/2
            processor.submit(new RegistrationRequest(participant(3), "AI"));   // queue: 2/2 (full)

            CompletableFuture<Void> blockedProducer = CompletableFuture.runAsync(() -> {
                try {
                    processor.submit(new RegistrationRequest(participant(4), "AI"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            Thread.sleep(300);
            assertFalse(blockedProducer.isDone(), "producer should wait while the queue is full");

            release.countDown();                                                // consumer can work again
            blockedProducer.get(5, TimeUnit.SECONDS);                           // producer gets its slot
        }

        assertTrue(consumerThreads.stream().allMatch(name -> name.startsWith("registration-consumer-")));
    }

    @Test
    @DisplayName("Closing finishes queued work, then rejects new submissions")
    void closeDrainsQueueThenRejects() throws Exception {
        SessionManager sessions = new InMemorySessionManager();
        sessions.addSession(new Session("AI", "Applied AI", 500));
        RegistrationService service = new RegistrationService(sessions, new InMemoryRegistrationRepository(), Clock.systemUTC());
        RegistrationQueueProcessor processor = new RegistrationQueueProcessor(service, 500, 2);
        List<CompletableFuture<RegistrationResult>> futures = new CopyOnWriteArrayList<>();
        for (int i = 1; i <= 300; i++) {
            futures.add(processor.submit(new RegistrationRequest(participant(i), "AI")));
        }

        processor.close();

        assertTrue(futures.stream().allMatch(f -> f.isDone() && f.join().isSuccess()));
        assertThrows(IllegalStateException.class,
                () -> processor.submit(new RegistrationRequest(participant(999), "AI")));
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("condition not met in time");
            }
            Thread.sleep(10);
        }
    }

    /** A session manager that blocks until released, to simulate slow processing. */
    private static final class SlowSessionManager implements SessionManager {
        private final CountDownLatch release;
        private final Set<String> threadNames;
        private final Session session = new Session("AI", "Applied AI", 100);

        SlowSessionManager(CountDownLatch release, Set<String> threadNames) {
            this.release = release;
            this.threadNames = threadNames;
        }

        @Override public void addSession(Session s) { }

        @Override
        public Optional<Session> findSession(String id) {
            threadNames.add(Thread.currentThread().getName());
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return Optional.of(session);
        }

        @Override public Collection<Session> getAllSessions() { return List.of(session); }
    }
}
