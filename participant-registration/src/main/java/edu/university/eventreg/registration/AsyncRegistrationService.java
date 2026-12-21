package edu.university.eventreg.registration;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Processes registration requests asynchronously on a fixed-size thread pool.
 *
 * <p>Each request becomes a {@link CompletableFuture}, so callers are never blocked
 * while registrations are processed, and many requests run in parallel.</p>
 */
public final class AsyncRegistrationService implements AutoCloseable {

    private final RegistrationService registrationService;
    private final ExecutorService executor;

    public AsyncRegistrationService(RegistrationService registrationService, int workerThreads) {
        this.registrationService = Objects.requireNonNull(registrationService, "registrationService");
        if (workerThreads <= 0) {
            throw new IllegalArgumentException("workerThreads must be positive");
        }
        this.executor = Executors.newFixedThreadPool(workerThreads, new NamedThreadFactory("registration-worker-"));
    }

    /**
     * Starts processing one request in the background and returns immediately.
     * An unexpected error is turned into a {@link RegistrationStatus#FAILED} result,
     * so one bad request never breaks a whole batch.
     */
    public CompletableFuture<RegistrationResult> registerAsync(RegistrationRequest request) {
        return CompletableFuture
                .supplyAsync(() -> registrationService.register(request), executor)
                .exceptionally(error -> RegistrationResult.rejected(request, RegistrationStatus.FAILED));
    }

    /**
     * Submits every request at once and completes when all of them have finished.
     * Results are in the same order as the requests.
     */
    public CompletableFuture<List<RegistrationResult>> registerAll(Collection<RegistrationRequest> requests) {
        List<CompletableFuture<RegistrationResult>> futures = requests.stream()
                .map(this::registerAsync)
                .toList();
        return CompletableFuture
                .allOf(futures.toArray(CompletableFuture[]::new))
                .thenApply(done -> futures.stream().map(CompletableFuture::join).toList());
    }

    /** Stops accepting work and waits for running registrations to finish. */
    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
