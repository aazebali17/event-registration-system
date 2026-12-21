package edu.university.eventreg.records;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * An immutable record proving that a participant holds a seat in a session.
 *
 * @param registrationId  unique id of this registration
 * @param participantId   who registered
 * @param participantName display name of the participant
 * @param sessionId       which session they registered for
 * @param registeredAt    when the registration was confirmed
 */
public record RegistrationRecord(
        String registrationId,
        String participantId,
        String participantName,
        String sessionId,
        Instant registeredAt) {

    public RegistrationRecord {
        Objects.requireNonNull(registrationId, "registrationId");
        Objects.requireNonNull(participantId, "participantId");
        Objects.requireNonNull(participantName, "participantName");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(registeredAt, "registeredAt");
    }

    /** Creates a record with a freshly generated id. */
    public static RegistrationRecord create(String participantId, String participantName,
                                            String sessionId, Instant registeredAt) {
        return new RegistrationRecord(UUID.randomUUID().toString(),
                participantId, participantName, sessionId, registeredAt);
    }
}
