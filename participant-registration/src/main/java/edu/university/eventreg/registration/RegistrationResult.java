package edu.university.eventreg.registration;

import java.util.Objects;

/**
 * What happened to a {@link RegistrationRequest}.
 *
 * @param request        the original request
 * @param status         the outcome
 * @param registrationId id of the stored record when CONFIRMED, otherwise null
 */
public record RegistrationResult(RegistrationRequest request, RegistrationStatus status, String registrationId) {

    public RegistrationResult {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(status, "status");
    }

    static RegistrationResult confirmed(RegistrationRequest request, String registrationId) {
        return new RegistrationResult(request, RegistrationStatus.CONFIRMED, registrationId);
    }

    static RegistrationResult rejected(RegistrationRequest request, RegistrationStatus status) {
        return new RegistrationResult(request, status, null);
    }

    public boolean isSuccess() {
        return status.isSuccess();
    }
}
