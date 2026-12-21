package edu.university.eventreg.app;

import edu.university.eventreg.registration.RegistrationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("End-to-end concurrent registration demo")
class ConcurrentRegistrationDemoTest {

    @Test
    @DisplayName("200 participants: no session overbooked, duplicates caught, CSV written")
    void demoRunsEndToEnd(@TempDir Path dir) throws Exception {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        Path csv = dir.resolve("registrations.csv");

        DemoOutcome outcome = new ConcurrentRegistrationDemo(200, 42L, new PrintStream(console, true, StandardCharsets.UTF_8))
                .run(csv);

        assertTrue(outcome.capacityRespected());
        assertEquals(outcome.capacityPerSession(), outcome.confirmedPerSession(), "200 people should fill every session");
        assertTrue(outcome.queueSummary().count(RegistrationStatus.DUPLICATE) > 0, "duplicates should be detected");
        assertEquals(175, outcome.asyncSummary().count(RegistrationStatus.SESSION_FULL));

        long csvRows = Files.readAllLines(csv).size() - 1;
        assertEquals(50 + 30 + 20 + 25, csvRows);
        assertTrue(console.toString(StandardCharsets.UTF_8).contains("All sessions within capacity: true"));
    }
}
