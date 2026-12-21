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

    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Participant {
        requireText(id, "id");
        requireText(name, "name");
        requireText(email, "email");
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
