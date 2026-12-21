# Test Execution Results

**Command:** `mvn clean verify`
**Environment:** Java 17 (local, Windows 11) and Java 17 + 21 (GitHub Actions, Ubuntu)
**Result:** 56 tests, 0 failures, 0 errors, 0 skipped. **BUILD SUCCESS**

## Results per test class

| Module | Test class | Tests | Failures | What it checks |
|---|---|---:|---:|---|
| session-management | `SessionTest` | 7 | 0 | Seat reservation, release, capacity limit, input validation (TDD feature) |
| session-management | `SessionConcurrencyTest` | 5 | 0 | 1000 threads competing for 10 seats never exceed capacity (repeated 5×) |
| session-management | `InMemorySessionManagerTest` | 3 | 0 | Add/find sessions, duplicate session id, unknown session |
| registration-records | `InMemoryRegistrationRepositoryTest` | 6 | 0 | Save, duplicate rejection, ordering, remove, 200 concurrent duplicates store one |
| registration-records | `RegistrationReportGeneratorTest` | 4 | 0 | CSV export, CSV escaping, per-session counts, file output |
| participant-registration | `RegistrationServiceTest` › Valid registrations | 3 | 0 | Confirmed, stored, seat used, multiple sessions, clock time |
| participant-registration | `RegistrationServiceTest` › Duplicate registrations | 1 | 0 | Duplicate rejected and uses no extra seat |
| participant-registration | `RegistrationServiceTest` › Capacity limits | 2 | 0 | Full session rejects, rejected participant leaves no record |
| participant-registration | `RegistrationServiceTest` › Invalid requests | 1 | 0 | Unknown session rejected |
| participant-registration | `ParticipantTest` | 14 | 0 | Participant validation: parameterised valid and invalid emails, crafted ReDoS inputs, 254-char limit |
| participant-registration | `AsyncRegistrationServiceTest` | 6 | 0 | Thread pool + CompletableFuture: 500 requests / 50 seats, concurrent duplicates, ordering, error handling |
| participant-registration | `RegistrationQueueProcessorTest` | 3 | 0 | Producer-consumer: 4 producers × 250 requests, back-pressure, graceful shutdown |
| registration-app | `ConcurrentRegistrationDemoTest` | 1 | 0 | End-to-end demo: no session overbooked, duplicates caught, CSV written |
| **Total** | | **56** | **0** | |

## Required test scenarios (brief section c)

| Scenario | Tests |
|---|---|
| Valid registrations | `RegistrationServiceTest$ValidRegistrations`, `InMemoryRegistrationRepositoryTest.validRegistrationIsSaved`, `AsyncRegistrationServiceTest.singleAsyncRegistration` |
| Duplicate registrations | `RegistrationServiceTest$DuplicateRegistrations`, `InMemoryRegistrationRepositoryTest.duplicateRegistrationIsRejected`, `concurrentDuplicatesStoreOnlyOne`, `AsyncRegistrationServiceTest.concurrentDuplicatesUseOneSeat` |
| Capacity limits | `RegistrationServiceTest$CapacityLimits`, `SessionTest.fullSessionRejectsReservation`, `SessionConcurrencyTest`, `AsyncRegistrationServiceTest.concurrentRequestsRespectCapacity`, `RegistrationQueueProcessorTest.multipleProducersAndConsumersRespectCapacity` |

## Code coverage (JaCoCo)

| Module | Line coverage | Branch coverage |
|---|---:|---:|
| registration-records | 100% | 83% |
| session-management | 95% | 86% |
| participant-registration | 87% | 75% |
| **Overall (library modules)** | **91%** | |

HTML report after a build: `registration-app/target/site/jacoco-aggregate/index.html`
(also uploaded by every CI run as the `coverage-report` artifact).

## Defects found by the tests

| Found by | Defect | Fix |
|---|---|---|
| `SessionConcurrencyTest` (local) | Plain `int` seat counter over-booked under concurrency (11 seats taken out of 10) | Replaced with a `Semaphore` (commit `5a63233`) |
| `RegistrationQueueProcessorTest` (GitHub Actions only) | Consumer completed the future before updating its processed counter, so callers could see 999 instead of 1000 | Update the counter before completing the future (commit `623901e`) |
| SonarCloud rule `java:S8786` (on `main`) | Email regex could backtrack catastrophically (a crafted email took over 500 ms; ReDoS risk) and accepted `uni..edu` | Domain labels without dots, plus a 254-character limit, with new tests |
| SonarCloud rule `java:S5998` (on PR #2, flagging the first fix) | The repeated regex group `(?:\.[^@\s.]+)+` is matched recursively and can overflow the stack (the new test hit a `StackOverflowError`) | Regex with no repeated group, plus plain string checks for empty labels |

## Static analysis (SonarCloud)

| Analysis | Bugs | Vulnerabilities | Code smells | Duplication | Quality Gate |
|---|---:|---:|---:|---:|---|
| `main` before PR #2 | 0 | 0 | 1 (`java:S8786`) | 0.0% | – |
| PR #2 after first fix | 1 new (`java:S5998`) | 0 | 0 | 0.0% | **Failed** (reliability) |
| PR #2 after second fix | 0 | 0 | 0 | 0.0% | **Passed** |
