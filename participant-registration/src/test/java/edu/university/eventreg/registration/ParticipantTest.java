package edu.university.eventreg.registration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParticipantTest {

    @Test
    @DisplayName("A participant with id, name and valid email is accepted")
    void validParticipant() {
        assertDoesNotThrow(() -> new Participant("P1", "Ali Khan", "ali@uni.edu"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-at-sign", "two@@uni.edu", "missing@domain", "spaces in@uni.edu"})
    @DisplayName("Invalid emails are rejected")
    void invalidEmailRejected(String email) {
        assertThrows(IllegalArgumentException.class, () -> new Participant("P1", "Ali", email));
    }

    @Test
    @DisplayName("Blank id or name is rejected")
    void blankFieldsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Participant("", "Ali", "ali@uni.edu"));
        assertThrows(IllegalArgumentException.class, () -> new Participant("P1", " ", "ali@uni.edu"));
    }
}
