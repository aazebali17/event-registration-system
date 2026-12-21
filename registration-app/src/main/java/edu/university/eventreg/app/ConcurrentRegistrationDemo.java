package edu.university.eventreg.app;

import edu.university.eventreg.records.InMemoryRegistrationRepository;
import edu.university.eventreg.records.RegistrationReportGenerator;
import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.registration.AsyncRegistrationService;
import edu.university.eventreg.registration.Participant;
import edu.university.eventreg.registration.RegistrationQueueProcessor;
import edu.university.eventreg.registration.RegistrationRequest;
import edu.university.eventreg.registration.RegistrationResult;
import edu.university.eventreg.registration.RegistrationSummary;
import edu.university.eventreg.session.InMemorySessionManager;
import edu.university.eventreg.session.Session;
import edu.university.eventreg.session.SessionManager;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Simulates registration opening for a conference: many participants register at the same moment.
 *
 * <ol>
 *   <li><b>Phase 1 - producer-consumer:</b> 3 producer threads push requests into a bounded queue,
 *       4 consumer threads process them.</li>
 *   <li><b>Phase 2 - CompletableFuture:</b> a late-opening workshop is registered for in one async batch
 *       on a thread pool.</li>
 *   <li><b>Report:</b> seats per session, outcome counts, and a CSV of all registration records.</li>
 * </ol>
 */
public final class ConcurrentRegistrationDemo {

    private static final String[] FIRST_NAMES = {"Ali", "Sara", "Omar", "Ayesha", "Bilal", "Fatima", "Hamza", "Zainab"};
    private static final String[] LAST_NAMES = {"Khan", "Ahmed", "Raza", "Malik", "Hussain", "Iqbal"};
    private static final List<String> MAIN_SESSIONS = List.of("AI", "SEC", "CLOUD");
    private static final String WORKSHOP = "WORKSHOP";
    private static final int PRODUCERS = 3;
    private static final int CONSUMERS = 4;
    private static final int QUEUE_CAPACITY = 64;
    private static final int ASYNC_THREADS = 8;
    private static final int LOGGED_LINES = 15;

    private final int participantCount;
    private final Random random;
    private final PrintStream out;

    public ConcurrentRegistrationDemo(int participantCount, long seed, PrintStream out) {
        if (participantCount <= 0) {
            throw new IllegalArgumentException("participantCount must be positive");
        }
        this.participantCount = participantCount;
        this.random = new Random(seed);
        this.out = out;
    }

    public DemoOutcome run(Path csvFile) throws InterruptedException, ExecutionException, TimeoutException, IOException {
        SessionManager sessions = createSessions();
        RegistrationRepository repository = new InMemoryRegistrationRepository();
        LoggingRegistrationService service = new LoggingRegistrationService(
                sessions, repository, Clock.systemUTC(), out, LOGGED_LINES);
        List<Participant> participants = createParticipants();

        printHeader(sessions);
        RegistrationSummary queueSummary = runProducerConsumerPhase(service, participants);
        RegistrationSummary asyncSummary = runCompletableFuturePhase(service, participants);
        DemoOutcome outcome = buildOutcome(sessions, repository, queueSummary, asyncSummary);

        printReport(sessions, outcome, service);
        new RegistrationReportGenerator(repository).writeCsv(csvFile);
        out.println("Registration records written to: " + csvFile.toAbsolutePath());
        return outcome;
    }

    // ---------------------------------------------------------------- phase 1

    private RegistrationSummary runProducerConsumerPhase(LoggingRegistrationService service, List<Participant> participants)
            throws InterruptedException, ExecutionException, TimeoutException {
        List<RegistrationRequest> requests = createMainSessionRequests(participants);
        out.printf("%nPHASE 1: producer-consumer  (%d requests, %d producers -> queue[%d] -> %d consumers)%n",
                requests.size(), PRODUCERS, QUEUE_CAPACITY, CONSUMERS);

        List<CompletableFuture<RegistrationResult>> futures = new CopyOnWriteArrayList<>();
        long start = System.nanoTime();
        try (RegistrationQueueProcessor processor = new RegistrationQueueProcessor(service, QUEUE_CAPACITY, CONSUMERS)) {
            ExecutorService producers = Executors.newFixedThreadPool(PRODUCERS);
            for (List<RegistrationRequest> slice : split(requests, PRODUCERS)) {
                producers.submit(() -> {
                    for (RegistrationRequest request : slice) {
                        futures.add(processor.submit(request));
                    }
                    return null;
                });
            }
            producers.shutdown();
            if (!producers.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new TimeoutException("producers did not finish");
            }
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).get(30, TimeUnit.SECONDS);
        }
        RegistrationSummary summary = RegistrationSummary.of(futures.stream().map(CompletableFuture::join).toList());
        out.printf("Phase 1 finished in %d ms: %s%n", elapsedMillis(start), summary);
        return summary;
    }

    // ---------------------------------------------------------------- phase 2

    private RegistrationSummary runCompletableFuturePhase(LoggingRegistrationService service, List<Participant> participants)
            throws InterruptedException, ExecutionException, TimeoutException {
        List<RegistrationRequest> requests = participants.stream()
                .map(p -> new RegistrationRequest(p, WORKSHOP))
                .toList();
        out.printf("%nPHASE 2: CompletableFuture batch  (%d requests on a %d-thread pool)%n", requests.size(), ASYNC_THREADS);
        service.startNewPhase();

        long start = System.nanoTime();
        RegistrationSummary summary;
        try (AsyncRegistrationService async = new AsyncRegistrationService(service, ASYNC_THREADS)) {
            summary = async.registerAll(requests)
                    .thenApply(RegistrationSummary::of)
                    .get(30, TimeUnit.SECONDS);
        }
        out.printf("Phase 2 finished in %d ms: %s%n", elapsedMillis(start), summary);
        return summary;
    }

    // ---------------------------------------------------------------- set-up

    private static SessionManager createSessions() {
        SessionManager sessions = new InMemorySessionManager();
        sessions.addSession(new Session("AI", "Applied AI", 50));
        sessions.addSession(new Session("SEC", "Cyber Security", 30));
        sessions.addSession(new Session("CLOUD", "Cloud Computing", 20));
        sessions.addSession(new Session(WORKSHOP, "Hands-on Java Workshop", 25));
        return sessions;
    }

    private List<Participant> createParticipants() {
        List<Participant> participants = new ArrayList<>();
        for (int i = 1; i <= participantCount; i++) {
            String name = FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[(i / FIRST_NAMES.length) % LAST_NAMES.length];
            participants.add(new Participant(String.format("P%03d", i), name, "p" + i + "@uni.edu"));
        }
        return participants;
    }

    /** Each participant picks 1-3 sessions; about 1 in 10 accidentally submits one request twice. */
    private List<RegistrationRequest> createMainSessionRequests(List<Participant> participants) {
        List<RegistrationRequest> requests = new ArrayList<>();
        for (Participant participant : participants) {
            List<String> choices = new ArrayList<>(MAIN_SESSIONS);
            Collections.shuffle(choices, random);
            int sessionsWanted = 1 + random.nextInt(MAIN_SESSIONS.size());
            for (String sessionId : choices.subList(0, sessionsWanted)) {
                requests.add(new RegistrationRequest(participant, sessionId));
            }
            if (random.nextInt(10) == 0) {
                requests.add(new RegistrationRequest(participant, choices.get(0)));   // double-click duplicate
            }
        }
        Collections.shuffle(requests, random);
        return requests;
    }

    private static <T> List<List<T>> split(List<T> items, int parts) {
        List<List<T>> slices = new ArrayList<>();
        int size = (items.size() + parts - 1) / parts;
        for (int from = 0; from < items.size(); from += size) {
            slices.add(items.subList(from, Math.min(from + size, items.size())));
        }
        return slices;
    }

    // ---------------------------------------------------------------- report

    private static DemoOutcome buildOutcome(SessionManager sessions, RegistrationRepository repository,
                                            RegistrationSummary queueSummary, RegistrationSummary asyncSummary) {
        Map<String, Integer> confirmed = new LinkedHashMap<>();
        Map<String, Integer> capacity = new LinkedHashMap<>();
        for (String id : List.of("AI", "SEC", "CLOUD", WORKSHOP)) {
            confirmed.put(id, repository.findBySession(id).size());
            capacity.put(id, sessions.getSession(id).getCapacity());
        }
        return new DemoOutcome(confirmed, capacity, queueSummary, asyncSummary);
    }

    private void printHeader(SessionManager sessions) {
        out.println("=================================================================");
        out.println(" Conference Registration - concurrent processing demo");
        out.println("=================================================================");
        out.println("Participants: " + participantCount);
        for (String id : List.of("AI", "SEC", "CLOUD", WORKSHOP)) {
            Session s = sessions.getSession(id);
            out.printf("  %-8s %-24s capacity %d%n", s.getId(), s.getTitle(), s.getCapacity());
        }
    }

    private void printReport(SessionManager sessions, DemoOutcome outcome, LoggingRegistrationService service) {
        out.println();
        out.println("=================================================================");
        out.println(" FINAL SEAT ALLOCATION");
        out.println("=================================================================");
        for (Map.Entry<String, Integer> entry : outcome.confirmedPerSession().entrySet()) {
            int seats = outcome.capacityPerSession().get(entry.getKey());
            String check = entry.getValue() <= seats ? "OK - capacity respected" : "OVERBOOKED!";
            out.printf("  %-8s %3d / %3d seats   %s%n", entry.getKey(), entry.getValue(), seats, check);
        }
        out.println("Threads that processed registrations: " + service.threadNames());
        out.println("All sessions within capacity: " + outcome.capacityRespected());
        out.println("Free seats left: " + sessions.getAllSessions().stream().mapToInt(Session::getAvailableSeats).sum());
    }

    private static long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
