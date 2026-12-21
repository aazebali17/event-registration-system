package edu.university.eventreg.registration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class ParticipantTest {

    @Test
    @DisplayName("A participant with id, name and valid email is accepted")
    void validParticipant() {
        assertDoesNotThrow(() -> new Participant("P1", "Ali Khan", "ali@uni.edu"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ali@uni.edu", "ali.khan@cs.uni.edu.pk", "a+tag@x.io"})
    @DisplayName("Common valid email formats are accepted")
    void validEmailsAccepted(String email) {
        assertDoesNotThrow(() -> new Participant("P1", "Ali", email));
    }

    @Test
    @DisplayName("A crafted long email is rejected quickly (no regex backtracking - Sonar java:S8786)")
    void maliciousEmailRejectedQuickly() {
        String crafted = "a@" + "b.".repeat(20_000) + "@";

        assertTimeoutPreemptively(Duration.ofMillis(500),
                () -> assertThrows(IllegalArgumentException.class, () -> new Participant("P1", "Ali", crafted)));
    }

    @Test
    @DisplayName("A crafted email within the length limit is also rejected quickly")
    void maliciousEmailWithinLengthLimitRejectedQuickly() {
        String crafted = "a@" + "b.".repeat(125) + "@";   // 253 characters

        assertTimeoutPreemptively(Duration.ofMillis(500),
                () -> assertThrows(IllegalArgumentException.class, () -> new Participant("P1", "Ali", crafted)));
    }

    @Test
    @DisplayName("Emails longer than 254 characters are rejected")
    void overlongEmailRejected() {
        String longest = "a".repeat(Participant.MAX_EMAIL_LENGTH - "@uni.edu".length()) + "@uni.edu";

        assertDoesNotThrow(() -> new Participant("P1", "Ali", longest));
        assertThrows(IllegalArgumentException.class, () -> new Participant("P1", "Ali", "a" + longest));
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-at-sign", "two@@uni.edu", "missing@domain", "spaces in@uni.edu", "dots@uni..edu", "end@uni.edu."})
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
