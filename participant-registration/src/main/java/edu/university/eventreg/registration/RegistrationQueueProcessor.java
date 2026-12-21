package edu.university.eventreg.registration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Producer-consumer pipeline for registration requests.
 *
 * <pre>
 *   producers ──submit()──▶ [ bounded BlockingQueue ] ──take()──▶ consumer threads ──▶ RegistrationService
 * </pre>
 *
 * <ul>
 *   <li><b>Producers</b> (any thread, e.g. web requests) call {@link #submit} and immediately get a
 *       {@link CompletableFuture} for the result.</li>
 *   <li>The queue is <b>bounded</b>: when it is full, {@code submit} blocks. This back-pressure stops a
 *       flood of requests from exhausting memory.</li>
 *   <li><b>Consumers</b> are a fixed pool of threads that take requests off the queue and process them.</li>
 *   <li>Shutdown uses the "poison pill" pattern: one special job per consumer tells it to stop.</li>
 * </ul>
 */
public final class RegistrationQueueProcessor implements AutoCloseable {

    private record Job(RegistrationRequest request, CompletableFuture<RegistrationResult> result) { }

    /** Special job that tells a consumer to stop. Compared by identity. */
    private static final Job POISON_PILL = new Job(null, null);

    private final RegistrationService registrationService;
    private final BlockingQueue<Job> queue;
    private final ExecutorService consumers;
    private final int consumerCount;
    private final AtomicLong processed = new AtomicLong();
    private volatile boolean accepting = true;

    public RegistrationQueueProcessor(RegistrationService registrationService, int queueCapacity, int consumerCount) {
        this.registrationService = Objects.requireNonNull(registrationService, "registrationService");
        if (queueCapacity <= 0 || consumerCount <= 0) {
            throw new IllegalArgumentException("queueCapacity and consumerCount must be positive");
        }
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
        this.consumerCount = consumerCount;
        this.consumers = Executors.newFixedThreadPool(consumerCount, new NamedThreadFactory("registration-consumer-"));
        for (int i = 0; i < consumerCount; i++) {
            consumers.execute(this::consumeUntilPoisoned);
        }
    }

    /**
     * Producer side: puts a request on the queue, blocking while the queue is full.
     *
     * @return a future that completes when a consumer has processed the request
     * @throws IllegalStateException if the processor has been closed
     * @throws InterruptedException  if interrupted while waiting for queue space
     */
    public CompletableFuture<RegistrationResult> submit(RegistrationRequest request) throws InterruptedException {
        Objects.requireNonNull(request, "request");
        if (!accepting) {
            throw new IllegalStateException("processor is closed");
        }
        Job job = new Job(request, new CompletableFuture<>());
        queue.put(job);
        return job.result();
    }

    /** Consumer side: runs on each consumer thread until it receives the poison pill. */
    private void consumeUntilPoisoned() {
        try {
            while (true) {
                Job job = queue.take();
                if (job == POISON_PILL) {
                    return;
                }
                RegistrationResult result = process(job.request());
                processed.incrementAndGet();   // count BEFORE completing, so anyone woken by the
                job.result().complete(result); // future already sees the updated count
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private RegistrationResult process(RegistrationRequest request) {
        try {
            return registrationService.register(request);
        } catch (RuntimeException e) {
            return RegistrationResult.rejected(request, RegistrationStatus.FAILED);
        }
    }

    public int getQueueSize() {
        return queue.size();
    }

    public long getProcessedCount() {
        return processed.get();
    }

    /**
     * Stops accepting new requests, lets consumers finish everything already queued,
     * then stops the consumer threads.
     */
    @Override
    public void close() {
        accepting = false;
        try {
            for (int i = 0; i < consumerCount; i++) {
                queue.put(POISON_PILL);    // queued behind real work, so that work finishes first
            }
            consumers.shutdown();
            if (!consumers.awaitTermination(30, TimeUnit.SECONDS)) {
                consumers.shutdownNow();
            }
        } catch (InterruptedException e) {
            consumers.shutdownNow();
            Thread.currentThread().interrupt();
        } finally {
            failLeftoverJobs();
        }
    }

    /** Any job that slipped in after shutdown still gets an answer instead of hanging forever. */
    private void failLeftoverJobs() {
        List<Job> leftovers = new ArrayList<>();
        queue.drainTo(leftovers);
        for (Job job : leftovers) {
            if (job != POISON_PILL) {
                job.result().complete(RegistrationResult.rejected(job.request(), RegistrationStatus.FAILED));
            }
        }
    }
}
