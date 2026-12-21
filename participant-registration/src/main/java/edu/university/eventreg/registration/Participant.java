package edu.university.eventreg.registration;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A person attending the conference.
 *
 * @param id    unique participant id (e.g. student or staff number)
 * @param name  display name
 * @param email contact email
 */
public record Participant(String id, String name, String email) {

    /**
     * local@label.label[.label...]. Domain labels cannot contain dots, so there is only one way
     * to match any input: linear time, no catastrophic backtracking (Sonar rule java:S8786).
     */
    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+$");

    /** Longest valid email address (RFC 5321). Checked first so huge inputs never reach the regex. */
    static final int MAX_EMAIL_LENGTH = 254;

    public Participant {
        requireText(id, "id");
        requireText(name, "name");
        requireText(email, "email");
        if (email.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException("email longer than " + MAX_EMAIL_LENGTH + " characters");
        }
        if (!SIMPLE_EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("invalid email: " + email);
        }
    }

    private static void requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
