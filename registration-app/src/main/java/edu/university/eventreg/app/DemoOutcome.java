package edu.university.eventreg.app;

import edu.university.eventreg.registration.RegistrationSummary;

import java.util.Map;

/**
 * What the demo produced, so it can be checked by tests.
 *
 * @param confirmedPerSession session id to number of stored registrations
 * @param capacityPerSession  session id to capacity
 * @param queueSummary        outcomes of the producer-consumer phase
 * @param asyncSummary        outcomes of the CompletableFuture phase
 */
public record DemoOutcome(Map<String, Integer> confirmedPerSession,
                          Map<String, Integer> capacityPerSession,
                          RegistrationSummary queueSummary,
                          RegistrationSummary asyncSummary) {

    /** True if no session holds more registrations than it has seats. */
    public boolean capacityRespected() {
        return confirmedPerSession.entrySet().stream()
                .allMatch(e -> e.getValue() <= capacityPerSession.get(e.getKey()));
    }
}
