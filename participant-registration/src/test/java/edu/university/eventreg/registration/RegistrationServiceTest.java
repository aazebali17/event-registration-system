package edu.university.eventreg.registration;

import edu.university.eventreg.records.InMemoryRegistrationRepository;
import edu.university.eventreg.records.RegistrationRepository;
import edu.university.eventreg.session.InMemorySessionManager;
import edu.university.eventreg.session.Session;
import edu.university.eventreg.session.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RegistrationService")
class RegistrationServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-21T09:00:00Z"), ZoneOffset.UTC);

    private SessionManager sessions;
    private RegistrationRepository repository;
    private RegistrationService service;

    private final Participant ali = new Participant("P1", "Ali Khan", "ali@uni.edu");
    private final Participant sara = new Participant("P2", "Sara Ahmed", "sara@uni.edu");
    private final Participant omar = new Participant("P3", "Omar Raza", "omar@uni.edu");

    @BeforeEach
    void setUp() {
        sessions = new InMemorySessionManager();
        sessions.addSession(new Session("AI", "Applied AI", 2));
        sessions.addSession(new Session("SEC", "Cyber Security", 10));
        repository = new InMemoryRegistrationRepository();
        service = new RegistrationService(sessions, repository, FIXED_CLOCK);
    }

    @Nested
    @DisplayName("Valid registrations")
    class ValidRegistrations {

        @Test
        @DisplayName("are confirmed, stored, and take one seat")
        void validRegistrationIsConfirmed() {
            RegistrationResult result = service.register(new RegistrationRequest(ali, "AI"));

            assertEquals(RegistrationStatus.CONFIRMED, result.status());
            assertNotNull(result.registrationId());
            assertTrue(repository.exists("P1", "AI"));
            assertEquals(1, sessions.getSession("AI").getAvailableSeats());
        }

        @Test
        @DisplayName("allow one participant to join several sessions")
        void participantCanJoinMultipleSessions() {
            assertTrue(service.register(new RegistrationRequest(ali, "AI")).isSuccess());
            assertTrue(service.register(new RegistrationRequest(ali, "SEC")).isSuccess());

            assertEquals(2, repository.findByParticipant("P1").size());
        }

        @Test
        @DisplayName("record the time from the injected clock")
        void recordUsesClockTime() {
            service.register(new RegistrationRequest(ali, "AI"));

            assertEquals(FIXED_CLOCK.instant(), repository.findAll().get(0).registeredAt());
        }
    }

    @Nested
    @DisplayName("Duplicate registrations")
    class DuplicateRegistrations {

        @Test
        @DisplayName("are rejected and do not use a second seat")
        void duplicateIsRejected() {
            service.register(new RegistrationRequest(ali, "AI"));

            RegistrationResult second = service.register(new RegistrationRequest(ali, "AI"));

            assertEquals(RegistrationStatus.DUPLICATE, second.status());
            assertNull(second.registrationId());
            assertEquals(1, repository.count());
            assertEquals(1, sessions.getSession("AI").getAvailableSeats());
        }
    }

    @Nested
    @DisplayName("Capacity limits")
    class CapacityLimits {

        @Test
        @DisplayName("reject participants once the session is full")
        void fullSessionRejectsParticipant() {
            service.register(new RegistrationRequest(ali, "AI"));
            service.register(new RegistrationRequest(sara, "AI"));

            RegistrationResult third = service.register(new RegistrationRequest(omar, "AI"));

            assertEquals(RegistrationStatus.SESSION_FULL, third.status());
            assertEquals(0, sessions.getSession("AI").getAvailableSeats());
        }

        @Test
        @DisplayName("leave no record behind for a rejected participant")
        void rejectedParticipantHasNoRecord() {
            service.register(new RegistrationRequest(ali, "AI"));
            service.register(new RegistrationRequest(sara, "AI"));
            service.register(new RegistrationRequest(omar, "AI"));

            assertFalse(repository.exists("P3", "AI"));
            assertEquals(2, repository.findBySession("AI").size());
        }
    }

    @Nested
    @DisplayName("Invalid requests")
    class InvalidRequests {

        @Test
        @DisplayName("for an unknown session are rejected")
        void unknownSessionIsRejected() {
            RegistrationResult result = service.register(new RegistrationRequest(ali, "NOPE"));

            assertEquals(RegistrationStatus.SESSION_NOT_FOUND, result.status());
            assertEquals(0, repository.count());
        }
    }
}
