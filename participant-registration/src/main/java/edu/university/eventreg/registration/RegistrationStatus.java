package edu.university.eventreg.registration;

/** Outcome of a registration request. */
public enum RegistrationStatus {
    /** A seat was reserved and a registration record was stored. */
    CONFIRMED,
    /** The participant is already registered for this session. */
    DUPLICATE,
    /** The session has no seats left. */
    SESSION_FULL,
    /** No session exists with the requested id. */
    SESSION_NOT_FOUND,
    /** The request could not be processed (unexpected error). */
    FAILED;

    public boolean isSuccess() {
        return this == CONFIRMED;
    }
}
