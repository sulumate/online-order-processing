# ADR 002: Combine idempotency, compensation and a transactional outbox

- Status: Accepted
- Date: 2026-12-06

## Context

Checkout changes database state and calls payment and shipping systems. A database transaction cannot atomically commit an external API call. Retries can also duplicate those calls unless the request has a stable identity.

## Decision

Use three complementary mechanisms:

1. Require a customer-scoped idempotency key and persist a request fingerprint with the order.
2. Track completed gateway steps and invoke idempotent compensation in reverse order when a later step fails.
3. Store order events in an outbox table in the same transaction as the order.

Product rows use pessimistic locks, and a database unique constraint protects the idempotency scope.

## Consequences

Positive:

- ordinary client retries do not create duplicate orders;
- a failed delivery does not leave a successful demo payment unrefunded;
- stock changes roll back with the order;
- a committed order always has its corresponding event record.

Trade-offs:

- external actions are not truly atomic with the database;
- the current synchronous workflow can increase transaction time;
- production-grade outbox publishing needs row claiming, retry backoff and dead-letter handling;
- a real payment provider must receive its own idempotency key.

The design is intentionally a small saga-like workflow, not a claim of complete distributed transaction guarantees.
