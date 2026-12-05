# Contributing

Thank you for improving OrderFlow.

## Development setup

1. Install JDK 21+ and Node 24 LTS.
2. Run `./mvnw verify` from the repository root.
3. Run `npm ci && npm run test` in `frontend`.
4. Start the backend and frontend with the commands in the README, or use `docker compose up --build`.

## Change guidelines

- keep controllers thin and put workflow rules in services/entities;
- use request/response DTOs instead of exposing JPA entities;
- add a Flyway migration for every schema change;
- add a regression test for bug fixes;
- preserve customer ownership checks on order queries;
- never commit real credentials, tokens or customer data;
- clearly label demo adapters and simulated behavior;
- prefer small commits that explain one meaningful change.

## Before opening a pull request

```bash
./mvnw verify

cd frontend
npm run lint
npm run test
npm run build
```

If Docker is running, Maven also executes the PostgreSQL compatibility integration test.

In the pull request, describe the user-visible behavior, the failure path you considered and the verification you ran.
