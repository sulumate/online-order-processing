# OrderFlow

OrderFlow is a student-built order orchestration platform evolving from a small Facade-pattern assignment into a production-minded full-stack application.

The new platform is being developed with Java 21, Spring Boot, PostgreSQL, Flyway, React and TypeScript. The original Java 17 classroom implementation, its report and verification evidence remain available under [`legacy/order-facade`](legacy/order-facade/README.md) so the repository shows the project honestly from its first version.

## Current development status

The `codex/order-platform` branch contains the in-progress 2.0 architecture. The first milestone establishes:

- a reproducible Maven multi-module build;
- a Spring Boot backend baseline;
- database migrations that work with PostgreSQL and the local H2 profile;
- health, readiness and Prometheus actuator endpoints;
- OpenAPI dependencies ready for the API modules;
- Java 21 compilation while preserving the original Java 17 assignment.

## Run the backend

```bash
./mvnw verify
./mvnw -pl backend spring-boot:run
```

The local profile uses an in-memory PostgreSQL-compatible H2 database so a first-time contributor can start immediately. Docker Compose and PostgreSQL support are added in the platform milestone.

## Project story

This repository intentionally keeps the student origin visible. It does not claim that classroom simulations are real payments, deliveries or notifications. Each production-minded capability is added with tests and documentation as the project grows.

