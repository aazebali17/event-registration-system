package edu.university.eventreg.registration;

import edu.university.eventreg.records.RegistrationRecord;
import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.session.Session;
import edu.university.eventreg.session.SessionManager;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

/**
 * Registers participants for sessions. Thread-safe: may be called from many threads at once.
 *
 * <p>Depends only on the {@link SessionManager} and {@link RegistrationRepository} interfaces,
 * which are passed in through the constructor (dependency injection).</p>
 */
public class RegistrationService {

    private final SessionManager sessions;
    private final RegistrationRepository repository;
    private final Clock clock;

    public RegistrationService(SessionManager sessions, RegistrationRepository repository, Clock clock) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Processes one request.
     *
     * <ol>
     *   <li>Claim the (participant, session) pair by saving the record atomically.
     *       If it is already taken the request is a duplicate and no seat is used.</li>
     *   <li>Try to reserve a seat. If the session is full, roll back the claim.</li>
     * </ol>
     */
    public RegistrationResult register(RegistrationRequest request) {
        Objects.requireNonNull(request, "request");
        Optional<Session> session = sessions.findSession(request.sessionId());
        if (session.isEmpty()) {
            return RegistrationResult.rejected(request, RegistrationStatus.SESSION_NOT_FOUND);
        }

        Participant participant = request.participant();
        RegistrationRecord registrationRecord = RegistrationRecord.create(
                participant.id(), participant.name(), request.sessionId(), clock.instant());

        if (!repository.saveIfAbsent(registrationRecord)) {
            return RegistrationResult.rejected(request, RegistrationStatus.DUPLICATE);
        }
        if (!session.get().tryReserveSeat()) {
            repository.remove(participant.id(), request.sessionId());
            return RegistrationResult.rejected(request, RegistrationStatus.SESSION_FULL);
        }
        return RegistrationResult.confirmed(request, registrationRecord.registrationId());
    }
}
