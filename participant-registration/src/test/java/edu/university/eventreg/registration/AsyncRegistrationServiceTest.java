package edu.university.eventreg.registration;

import edu.university.eventreg.records.InMemoryRegistrationRepository;
import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.session.InMemorySessionManager;
import edu.university.eventreg.session.Session;
import edu.university.eventreg.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("AsyncRegistrationService (thread pool + CompletableFuture)")
class AsyncRegistrationServiceTest {

    private SessionManager sessions;
    private RegistrationRepository repository;
    private AsyncRegistrationService asyncService;

    @BeforeEach
    void setUp() {
        sessions = new InMemorySessionManager();
        repository = new InMemoryRegistrationRepository();
        RegistrationService service = new RegistrationService(sessions, repository, Clock.systemUTC());
        asyncService = new AsyncRegistrationService(service, 16);
    }

    @AfterEach
    void tearDown() {
        asyncService.close();
    }

    private static List<RegistrationRequest> requests(int participants, String sessionId) {
        return IntStream.rangeClosed(1, participants)
                .mapToObj(i -> new Participant("P" + i, "Participant " + i, "p" + i + "@uni.edu"))
                .map(p -> new RegistrationRequest(p, sessionId))
                .toList();
    }

    @Test
    @DisplayName("A single async registration completes with CONFIRMED")
    void singleAsyncRegistration() throws Exception {
        sessions.addSession(new Session("AI", "Applied AI", 5));
        RegistrationRequest request = requests(1, "AI").get(0);

        RegistrationResult result = asyncService.registerAsync(request).get(5, TimeUnit.SECONDS);

        assertEquals(RegistrationStatus.CONFIRMED, result.status());
    }

    @Test
    @DisplayName("500 concurrent requests for 50 seats: exactly 50 confirmed")
    void concurrentRequestsRespectCapacity() throws Exception {
        sessions.addSession(new Session("AI", "Applied AI", 50));

        List<RegistrationResult> results = asyncService.registerAll(requests(500, "AI")).get(10, TimeUnit.SECONDS);
        RegistrationSummary summary = RegistrationSummary.of(results);

        assertEquals(500, summary.total());
        assertEquals(50, summary.count(RegistrationStatus.CONFIRMED));
        assertEquals(450, summary.count(RegistrationStatus.SESSION_FULL));
        assertEquals(50, repository.findBySession("AI").size());
        assertEquals(0, sessions.getSession("AI").getAvailableSeats());
    }

    @Test
    @DisplayName("100 concurrent duplicate requests: one confirmed, one seat used")
    void concurrentDuplicatesUseOneSeat() throws Exception {
        sessions.addSession(new Session("AI", "Applied AI", 10));
        RegistrationRequest same = requests(1, "AI").get(0);
        List<RegistrationRequest> duplicates = Collections.nCopies(100, same);

        RegistrationSummary summary = RegistrationSummary.of(
                asyncService.registerAll(duplicates).get(10, TimeUnit.SECONDS));

        assertEquals(1, summary.count(RegistrationStatus.CONFIRMED));
        assertEquals(99, summary.count(RegistrationStatus.DUPLICATE));
        assertEquals(9, sessions.getSession("AI").getAvailableSeats());
    }

    @Test
    @DisplayName("Participants registering for several sessions at once fill each to its own capacity")
    void multipleSessionsConcurrently() throws Exception {
        sessions.addSession(new Session("AI", "Applied AI", 100));
        sessions.addSession(new Session("SEC", "Cyber Security", 50));
        sessions.addSession(new Session("CLOUD", "Cloud Computing", 20));
        List<RegistrationRequest> all = new ArrayList<>();
        for (String sessionId : List.of("AI", "SEC", "CLOUD")) {
            all.addAll(requests(300, sessionId));
        }

        asyncService.registerAll(all).get(10, TimeUnit.SECONDS);

        assertEquals(100, repository.findBySession("AI").size());
        assertEquals(50, repository.findBySession("SEC").size());
        assertEquals(20, repository.findBySession("CLOUD").size());
    }

    @Test
    @DisplayName("Results come back in the same order as the requests")
    void resultsKeepRequestOrder() throws Exception {
        sessions.addSession(new Session("AI", "Applied AI", 100));
        List<RegistrationRequest> requests = requests(50, "AI");

        List<RegistrationResult> results = asyncService.registerAll(requests).get(10, TimeUnit.SECONDS);

        assertEquals(requests, results.stream().map(RegistrationResult::request).toList());
    }

    @Test
    @DisplayName("An unexpected error becomes a FAILED result instead of crashing the batch")
    void errorBecomesFailedResult() throws Exception {
        SessionManager broken = new SessionManager() {
            @Override public void addSession(Session session) { }
            @Override public Optional<Session> findSession(String id) { throw new IllegalStateException("db down"); }
            @Override public Collection<Session> getAllSessions() { return List.of(); }
        };
        try (AsyncRegistrationService failing = new AsyncRegistrationService(
                new RegistrationService(broken, repository, Clock.systemUTC()), 2)) {

            RegistrationResult result = failing.registerAsync(requests(1, "AI").get(0)).get(5, TimeUnit.SECONDS);

            assertEquals(RegistrationStatus.FAILED, result.status());
        }
    }
}
