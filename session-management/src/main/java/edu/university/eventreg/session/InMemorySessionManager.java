package edu.university.eventreg.session;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe, in-memory {@link SessionManager}. */
public final class InMemorySessionManager implements SessionManager {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    @Override
    public void addSession(Session session) {
        Objects.requireNonNull(session, "session must not be null");
        Session existing = sessions.putIfAbsent(session.getId(), session);
        if (existing != null) {
            throw new IllegalArgumentException("session already exists: " + session.getId());
        }
    }

    @Override
    public Optional<Session> findSession(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    @Override
    public Collection<Session> getAllSessions() {
        return List.copyOf(sessions.values());
    }
}
