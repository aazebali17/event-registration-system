# Event Registration System

[![CI](https://github.com/aazebali17/event-registration-system/actions/workflows/ci.yml/badge.svg)](https://github.com/aazebali17/event-registration-system/actions/workflows/ci.yml)

A small-scale registration system for a university technical conference. When registration opens, a
large number of participants register for multiple sessions at the same time. The system processes those
requests concurrently, never lets a session exceed its capacity, rejects duplicate registrations, and
produces registration records.

Built with **Java 17** and **Maven**, using clean code principles, asynchronous programming, test-driven
development, and CI/CD with GitHub Actions.

## Architecture

The project is a Maven multi-module build. Each module has one responsibility (high cohesion), and modules
only depend on each other through interfaces (low coupling).

```mermaid
graph TD
    APP["registration-app<br/>runnable demo"] --> REG["participant-registration<br/>RegistrationService, async, producer-consumer"]
    APP --> SES
    APP --> REC
    REG -->|SessionManager interface| SES["session-management<br/>Session (Semaphore), SessionManager"]
    REG -->|RegistrationRepository interface| REC["registration-records<br/>RegistrationRecord, repository, CSV report"]
```

| Module | Responsibility | Key classes |
|---|---|---|
| `session-management` | Conference sessions and thread-safe seat capacity | `Session`, `SessionManager`, `InMemorySessionManager` |
| `registration-records` | Stores registration records and generates reports | `RegistrationRecord`, `RegistrationRepository`, `RegistrationReportGenerator` |
| `participant-registration` | Processes registration requests | `RegistrationService`, `AsyncRegistrationService`, `RegistrationQueueProcessor` |
| `registration-app` | Runnable demo that wires everything together | `RegistrationApp`, `ConcurrentRegistrationDemo` |

`session-management` and `registration-records` depend on nothing. Only `participant-registration` depends
on both, and only through their interfaces, which are passed in through its constructor.

## Concurrency design

| Requirement | Technique | Where |
|---|---|---|
| Process many requests concurrently | `ExecutorService` fixed thread pools | `AsyncRegistrationService`, `RegistrationQueueProcessor` |
| Asynchronous processing | `CompletableFuture` (`supplyAsync`, `allOf`, `thenApply`, `exceptionally`) | `AsyncRegistrationService` |
| Producer-consumer | Bounded `ArrayBlockingQueue`, consumer thread pool, poison-pill shutdown | `RegistrationQueueProcessor` |
| Never exceed session capacity | `Semaphore` with one permit per seat | `Session` |
| Never store duplicate registrations | `ConcurrentHashMap.putIfAbsent` (atomic check-and-insert) | `InMemoryRegistrationRepository` |

A registration first **claims** the (participant, session) pair, then **reserves a seat**. If the session is
full, the claim is rolled back. Duplicates are therefore rejected without ever holding a seat.

## Build, test and run

Requirements: JDK 17+ and Maven 3.9+.

```
mvn clean verify          # compile, run all 56 tests, coverage reports, package the JAR
mvn test -pl session-management          # one module
mvn test -pl participant-registration -am  # one module plus the modules it depends on
```

Run the concurrent registration demo (default 200 participants):

```
java -jar registration-app/target/event-registration-demo.jar [participants]
```

The demo runs a producer-consumer phase and a `CompletableFuture` phase, prints which thread handled each
request and the final seat allocation, and writes all records to `registrations.csv`.

## Testing

- **JUnit 5**: 56 tests covering valid registrations, duplicate registrations, capacity limits,
  concurrency (up to 1000 simultaneous threads), async processing and the producer-consumer pipeline.
- **TDD**: the session capacity feature was built red → green → refactor. See the commit history on
  `feature/session-management`.
- **JaCoCo**: 91% line coverage. Report: `registration-app/target/site/jacoco-aggregate/index.html`.

Full results: [docs/TEST-RESULTS.md](docs/TEST-RESULTS.md).

## Continuous integration and code quality

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on every push and pull request:

1. **Build & test** on Java 17 and 21: `mvn clean verify`, a JUnit summary, running the demo, and uploading the
   test reports, the JAR and the coverage report as artifacts.
2. **SonarCloud** (SonarQube as a service) static analysis with coverage, on pull requests and `main`.
   This needs a `SONAR_TOKEN` repository secret. SonarCloud flagged the email-validation regex twice
   (`java:S8786` backtracking, then `java:S5998` stack overflow in the first fix). Both were fixed on
   `feature/code-quality`, and the Quality Gate now passes with 0 issues.

## Git workflow

Every feature was developed on its own branch, then merged into `main` with a merge commit (or a pull request
with passing CI checks). Commits follow the *Conventional Commits* style (`feat:`, `fix:`, `test:`,
`refactor:`, `ci:`, `build:`, `docs:`).

| Branch | Content |
|---|---|
| `feature/session-management` | Session capacity (TDD red-green-refactor, Semaphore) |
| `feature/registration-records` | Records, repository, CSV report |
| `feature/participant-registration` | Registration service, thread pool, CompletableFuture, producer-consumer |
| `feature/concurrent-demo` | Runnable demo and executable JAR |
| `feature/ci-pipeline` | GitHub Actions workflow (PR #1) |
| `feature/code-quality` | JaCoCo coverage, SonarCloud analysis, fix for the Sonar finding (PR #2) |
| `docs/final-report` | README and test results (PR #3) |
