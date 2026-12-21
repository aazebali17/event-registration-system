package edu.university.eventreg.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemorySessionManagerTest {

    private SessionManager manager;

    @BeforeEach
    void setUp() {
        manager = new InMemorySessionManager();
    }

    @Test
    @DisplayName("An added session can be found by its id")
    void addedSessionCanBeFound() {
        Session session = new Session("S1", "Cloud Computing", 5);

        manager.addSession(session);

        assertSame(session, manager.getSession("S1"));
        assertEquals(1, manager.getAllSessions().size());
    }

    @Test
    @DisplayName("Adding two sessions with the same id is rejected")
    void duplicateSessionIdIsRejected() {
        manager.addSession(new Session("S1", "Cloud Computing", 5));

        assertThrows(IllegalArgumentException.class,
                () -> manager.addSession(new Session("S1", "Another Talk", 5)));
    }

    @Test
    @DisplayName("Looking up an unknown session fails clearly")
    void unknownSessionThrows() {
        assertTrue(manager.findSession("NOPE").isEmpty());
        assertThrows(SessionNotFoundException.class, () -> manager.getSession("NOPE"));
    }
}
