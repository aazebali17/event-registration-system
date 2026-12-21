# Event Registration System

[![CI](https://github.com/aazebali17/event-registration-system/actions/workflows/ci.yml/badge.svg)](https://github.com/aazebali17/event-registration-system/actions/workflows/ci.yml)

A small-scale registration system for a university technical conference, built with Java 17 and Maven.

## Modules

| Module | Responsibility |
|---|---|
| `session-management` | Conference sessions and thread-safe seat capacity |
| `registration-records` | Stores confirmed registration records |
| `participant-registration` | Processes registration requests |
| `registration-app` | Runnable demo that wires everything together |

## Build

```
mvn clean verify
```

## Run the concurrent registration demo

```
java -jar registration-app/target/event-registration-demo.jar [participants]
```

## Continuous Integration

GitHub Actions ([.github/workflows/ci.yml](.github/workflows/ci.yml)) builds and tests every push
and pull request on Java 17 and 21, runs the demo, and uploads the test reports and JAR.
