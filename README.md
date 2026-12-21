# Event Registration System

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
