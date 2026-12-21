package edu.university.eventreg.records;

import java.util.List;

/**
 * Public contract of the registration-records module.
 * A participant can hold at most one registration per session.
 */
public interface RegistrationRepository {

    /**
     * Stores the record unless this participant is already registered for this session.
     * The check and the insert happen atomically, so it is safe under concurrent calls.
     *
     * @return true if saved, false if it was a duplicate
     */
    boolean saveIfAbsent(RegistrationRecord registrationRecord);

    boolean exists(String participantId, String sessionId);

    /** Removes a registration (e.g. to roll back). Returns true if one was removed. */
    boolean remove(String participantId, String sessionId);

    List<RegistrationRecord> findBySession(String sessionId);

    List<RegistrationRecord> findByParticipant(String participantId);

    List<RegistrationRecord> findAll();

    int count();
}
