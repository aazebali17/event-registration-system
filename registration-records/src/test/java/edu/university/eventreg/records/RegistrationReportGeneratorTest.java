package edu.university.eventreg.records;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationReportGeneratorTest {

    private static final Instant T0 = Instant.parse("2026-12-21T09:00:00Z");

    private RegistrationRepository repository;
    private RegistrationReportGenerator generator;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRegistrationRepository();
        generator = new RegistrationReportGenerator(repository);
    }

    @Test
    @DisplayName("An empty repository produces only the CSV header")
    void emptyCsvHasOnlyHeader() {
        assertEquals(RegistrationReportGenerator.CSV_HEADER, generator.toCsv().strip());
    }

    @Test
    @DisplayName("CSV has one line per registration, and escapes commas in names")
    void csvContainsOneLinePerRegistration() {
        repository.saveIfAbsent(new RegistrationRecord("R1", "P1", "Khan, Ali", "S1", T0));
        repository.saveIfAbsent(new RegistrationRecord("R2", "P2", "Sara", "S2", T0.plusSeconds(1)));

        String[] lines = generator.toCsv().strip().split("\\R");

        assertEquals(3, lines.length);
        assertEquals("R1,P1,\"Khan, Ali\",S1,2026-12-21T09:00:00Z", lines[1]);
        assertEquals("R2,P2,Sara,S2,2026-12-21T09:00:01Z", lines[2]);
    }

    @Test
    @DisplayName("Counts registrations per session")
    void countsRegistrationsPerSession() {
        repository.saveIfAbsent(RegistrationRecord.create("P1", "A", "S1", T0));
        repository.saveIfAbsent(RegistrationRecord.create("P2", "B", "S1", T0));
        repository.saveIfAbsent(RegistrationRecord.create("P3", "C", "S2", T0));

        assertEquals(Map.of("S1", 2L, "S2", 1L), generator.countBySession());
    }

    @Test
    @DisplayName("CSV can be written to a file")
    void writesCsvFile(@TempDir Path dir) throws IOException {
        repository.saveIfAbsent(RegistrationRecord.create("P1", "A", "S1", T0));
        Path file = dir.resolve("registrations.csv");

        generator.writeCsv(file);

        assertTrue(Files.readString(file).startsWith(RegistrationReportGenerator.CSV_HEADER));
    }
}
