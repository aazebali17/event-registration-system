package edu.university.eventreg.registration;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/** How many requests ended in each {@link RegistrationStatus}. */
public record RegistrationSummary(Map<RegistrationStatus, Long> counts) {

    public RegistrationSummary {
        counts = Map.copyOf(counts);
    }

    public static RegistrationSummary of(Collection<RegistrationResult> results) {
        Map<RegistrationStatus, Long> counts = results.stream().collect(Collectors.groupingBy(
                RegistrationResult::status, () -> new EnumMap<>(RegistrationStatus.class), Collectors.counting()));
        return new RegistrationSummary(counts);
    }

    public long count(RegistrationStatus status) {
        return counts.getOrDefault(status, 0L);
    }

    public long total() {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("total=" + total());
        for (RegistrationStatus status : RegistrationStatus.values()) {
            text.append(", ").append(status).append('=').append(count(status));
        }
        return text.toString();
    }
}
