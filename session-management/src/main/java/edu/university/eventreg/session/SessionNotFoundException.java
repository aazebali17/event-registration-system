package edu.university.eventreg.session;

/** Thrown when a requested session id does not exist. */
public class SessionNotFoundException extends RuntimeException {

    public SessionNotFoundException(String sessionId) {
        super("session not found: " + sessionId);
    }
}
