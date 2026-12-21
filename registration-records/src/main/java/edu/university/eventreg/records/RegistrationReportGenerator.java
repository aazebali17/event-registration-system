package edu.university.eventreg.records;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Turns stored registrations into exportable records (CSV) and summaries. */
public final class RegistrationReportGenerator {

    static final String CSV_HEADER = "registrationId,participantId,participantName,sessionId,registeredAt";

    private final RegistrationRepository repository;

    public RegistrationReportGenerator(RegistrationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** All registrations as CSV, oldest first. */
    public String toCsv() {
        StringBuilder csv = new StringBuilder(CSV_HEADER).append(System.lineSeparator());
        for (RegistrationRecord r : repository.findAll()) {
            csv.append(String.join(",",
                            r.registrationId(),
                            escape(r.participantId()),
                            escape(r.participantName()),
                            escape(r.sessionId()),
                            r.registeredAt().toString()))
               .append(System.lineSeparator());
        }
        return csv.toString();
    }

    public void writeCsv(Path file) throws IOException {
        Files.writeString(file, toCsv(), StandardCharsets.UTF_8);
    }

    /** Number of registrations per session id, sorted by session id. */
    public Map<String, Long> countBySession() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(RegistrationRecord::sessionId, TreeMap::new, Collectors.counting()));
    }

    /** Quotes a CSV value if it contains a comma, quote or newline. */
    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
