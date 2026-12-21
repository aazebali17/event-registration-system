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
     * local@label.rest - the first domain label cannot contain a dot, and there is no repeated group,
     * so matching is linear: no catastrophic backtracking (Sonar java:S8786) and no recursion that
     * could overflow the stack (Sonar java:S5998). Empty labels are rejected separately.
     */
    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s.]+\\.[^@\\s]+$");

    /** Longest valid email address (RFC 5321). Checked first so huge inputs are rejected immediately. */
    static final int MAX_EMAIL_LENGTH = 254;

    public Participant {
        requireText(id, "id");
        requireText(name, "name");
        requireText(email, "email");
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("invalid email: " + email);
        }
    }

    private static boolean isValidEmail(String email) {
        return email.length() <= MAX_EMAIL_LENGTH
                && SIMPLE_EMAIL.matcher(email).matches()
                && !email.contains("..")       // no empty domain label in the middle
                && !email.endsWith(".");       // no empty last label
    }

    private static void requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
