# ADR 001: Keep a modular monolith

- Status: Accepted
- Date: 2026-12-06

## Context

The original assignment used independent in-memory services behind a Facade. Expanding each concern into a network service would add deployment, tracing and consistency work before the domain had earned that complexity.

The project is maintained by one student and should remain understandable in a code review or interview.

## Decision

Build one Spring Boot application with explicit packages for authentication, catalog, orders, payments, shipping and outbox events.

Use interfaces at external boundaries so mock gateways can later be replaced without changing the order workflow. Keep a single PostgreSQL database and transaction boundary for order, stock and outbox state.

## Consequences

Positive:

- one command starts the backend;
- database invariants and transactions remain straightforward;
- end-to-end tests are fast enough for every commit;
- module boundaries are visible without distributed-system overhead.

Trade-offs:

- modules can still be coupled through the shared process and schema;
- scaling one module independently is not possible;
- a long external call holds a database transaction in the current demo workflow.

If traffic or team ownership later requires service extraction, payment, shipping and outbox ports provide reasonable seams. Extraction is not justified for the current scale.
