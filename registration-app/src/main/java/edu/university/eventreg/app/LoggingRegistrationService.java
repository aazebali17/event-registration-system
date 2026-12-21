package edu.university.eventreg.app;

import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.registration.RegistrationRequest;
import edu.university.eventreg.registration.RegistrationResult;
import edu.university.eventreg.registration.RegistrationService;
import edu.university.eventreg.session.SessionManager;

import java.io.PrintStream;
import java.time.Clock;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demo-only wrapper that prints which thread handled each registration,
 * so the concurrency is visible on the console.
 */
final class LoggingRegistrationService extends RegistrationService {

    private final PrintStream out;
    private final int maxLoggedLines;
    private final AtomicInteger handled = new AtomicInteger();
    private final Set<String> threadNames = ConcurrentHashMap.newKeySet();

    LoggingRegistrationService(SessionManager sessions, RegistrationRepository repository, Clock clock,
                               PrintStream out, int maxLoggedLines) {
        super(sessions, repository, clock);
        this.out = out;
        this.maxLoggedLines = maxLoggedLines;
    }

    @Override
    public RegistrationResult register(RegistrationRequest request) {
        RegistrationResult result = super.register(request);
        String thread = Thread.currentThread().getName();
        threadNames.add(thread);
        int n = handled.incrementAndGet();
        if (n <= maxLoggedLines) {
            out.printf("  #%-4d [%-26s] %s -> %-8s : %s%n",
                    n, thread, request.participant().id(), request.sessionId(), result.status());
        } else if (n == maxLoggedLines + 1) {
            out.println("  ... (remaining requests processed silently)");
        }
        return result;
    }

    /** Starts logging again from #1, so each demo phase shows its first lines. */
    void startNewPhase() {
        handled.set(0);
    }

    /** Names of every thread that processed at least one registration, sorted. */
    Set<String> threadNames() {
        return new TreeSet<>(threadNames);
    }
}
