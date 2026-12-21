package edu.university.eventreg.app;

import java.nio.file.Path;

/**
 * Entry point. Usage: {@code java -jar event-registration-demo.jar [participants]}
 * (default 200 participants).
 */
public final class RegistrationApp {

    private static final int DEFAULT_PARTICIPANTS = 200;
    private static final long SEED = 42L;

    private RegistrationApp() {
    }

    public static void main(String[] args) throws Exception {
        int participants = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PARTICIPANTS;
        DemoOutcome outcome = new ConcurrentRegistrationDemo(participants, SEED, System.out)
                .run(Path.of("registrations.csv"));
        if (!outcome.capacityRespected()) {
            System.exit(1);
        }
    }
}
