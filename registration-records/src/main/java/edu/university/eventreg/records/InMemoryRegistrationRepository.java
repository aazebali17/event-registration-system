package edu.university.eventreg.records;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Thread-safe, in-memory {@link RegistrationRepository}.
 * Records are keyed by (participantId, sessionId), so {@code putIfAbsent} gives
 * atomic duplicate detection without any explicit locking.
 */
public final class InMemoryRegistrationRepository implements RegistrationRepository {

    private record Key(String participantId, String sessionId) { }

    private final Map<Key, RegistrationRecord> records = new ConcurrentHashMap<>();

    @Override
    public boolean saveIfAbsent(RegistrationRecord registrationRecord) {
        Objects.requireNonNull(registrationRecord, "registrationRecord");
        Key key = new Key(registrationRecord.participantId(), registrationRecord.sessionId());
        return records.putIfAbsent(key, registrationRecord) == null;
    }

    @Override
    public boolean exists(String participantId, String sessionId) {
        return records.containsKey(new Key(participantId, sessionId));
    }

    @Override
    public boolean remove(String participantId, String sessionId) {
        return records.remove(new Key(participantId, sessionId)) != null;
    }

    @Override
    public List<RegistrationRecord> findBySession(String sessionId) {
        return findWhere(r -> r.sessionId().equals(sessionId));
    }

    @Override
    public List<RegistrationRecord> findByParticipant(String participantId) {
        return findWhere(r -> r.participantId().equals(participantId));
    }

    @Override
    public List<RegistrationRecord> findAll() {
        return findWhere(r -> true);
    }

    @Override
    public int count() {
        return records.size();
    }

    /** Returns matching records, oldest first. */
    private List<RegistrationRecord> findWhere(Predicate<RegistrationRecord> filter) {
        return records.values().stream()
                .filter(filter)
                .sorted(Comparator.comparing(RegistrationRecord::registeredAt))
                .toList();
    }
}
