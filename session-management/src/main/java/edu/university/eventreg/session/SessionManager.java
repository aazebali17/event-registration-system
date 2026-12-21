package edu.university.eventreg.session;

import java.util.Collection;
import java.util.Optional;

/**
 * Public contract of the session-management module.
 * Other modules depend on this interface, never on the implementation (low coupling).
 */
public interface SessionManager {

    /** Adds a new session. Throws if a session with the same id already exists. */
    void addSession(Session session);

    Optional<Session> findSession(String sessionId);

    /** Returns the session or throws {@link SessionNotFoundException}. */
    default Session getSession(String sessionId) {
        return findSession(sessionId).orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    Collection<Session> getAllSessions();
}
