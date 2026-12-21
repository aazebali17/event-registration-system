package edu.university.eventreg.session;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TDD feature: a session must never accept more participants than its capacity.
 * The first four tests were written BEFORE the implementation (RED phase);
 * the rest were added while refactoring.
 */
class SessionTest {

    @Test
    @DisplayName("A new session has all seats available")
    void newSessionHasAllSeatsAvailable() {
        Session session = new Session("S1", "Cloud Computing", 3);

        assertEquals(3, session.getCapacity());
        assertEquals(3, session.getAvailableSeats());
    }

    @Test
    @DisplayName("Reserving a seat reduces the available seats by one")
    void reservingSeatReducesAvailableSeats() {
        Session session = new Session("S1", "Cloud Computing", 3);

        assertTrue(session.tryReserveSeat());
        assertEquals(2, session.getAvailableSeats());
    }

    @Test
    @DisplayName("A full session rejects further reservations")
    void fullSessionRejectsReservation() {
        Session session = new Session("S1", "Cloud Computing", 2);

        assertTrue(session.tryReserveSeat());
        assertTrue(session.tryReserveSeat());
        assertFalse(session.tryReserveSeat(), "capacity of 2 must not be exceeded");
        assertEquals(0, session.getAvailableSeats());
    }

    @Test
    @DisplayName("Releasing a seat makes it available again")
    void releasingSeatMakesItAvailableAgain() {
        Session session = new Session("S1", "Cloud Computing", 1);
        session.tryReserveSeat();

        session.releaseSeat();

        assertEquals(1, session.getAvailableSeats());
        assertTrue(session.tryReserveSeat());
    }

    @Test
    @DisplayName("Releasing when nothing is reserved does not create extra seats")
    void releasingWithoutReservationDoesNotExceedCapacity() {
        Session session = new Session("S1", "Cloud Computing", 2);

        session.releaseSeat();

        assertEquals(2, session.getAvailableSeats());
    }

    @Test
    @DisplayName("A session must have a positive capacity")
    void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Session("S1", "Cloud Computing", 0));
    }

    @Test
    @DisplayName("A session must have an id and title")
    void rejectsBlankIdOrTitle() {
        assertThrows(IllegalArgumentException.class, () -> new Session(" ", "Cloud Computing", 5));
        assertThrows(NullPointerException.class, () -> new Session("S1", null, 5));
    }
}
