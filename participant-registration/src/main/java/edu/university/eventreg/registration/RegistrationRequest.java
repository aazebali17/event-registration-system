package edu.university.eventreg.registration;

import java.util.Objects;

/** A participant asking for a seat in one session. */
public record RegistrationRequest(Participant participant, String sessionId) {

    public RegistrationRequest {
        Objects.requireNonNull(participant, "participant");
        Objects.requireNonNull(sessionId, "sessionId");
    }
}
