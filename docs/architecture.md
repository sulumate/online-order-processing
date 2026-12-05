# OrderFlow architecture

## Goals

OrderFlow is deliberately small enough for one student to understand end to end, but it models the failure cases that a plain CRUD shop usually ignores:

1. a client may retry the same checkout;
2. two customers may request the final unit at the same time;
3. payment may succeed before delivery fails;
4. a customer may try to access another customer's order;
5. the database may commit while an event broker is temporarily unavailable.

The architecture favors explicit code and testable boundaries over distributed-system theatre.

## Modules

| Module | Responsibility | Important types |
| --- | --- | --- |
| `auth` | Accounts, roles, demo seeding and JWT issuance | `AuthService`, `UserAccount`, `JwtTokenService` |
| `catalog` | Public product discovery and admin inventory operations | `Product`, `ProductService`, `ProductRepository` |
| `order` | Checkout, history, cancellation and consistency rules | `OrderService`, `CustomerOrder`, `OrderItem` |
| `payment` | Port plus deterministic demo adapter | `PaymentGateway`, `MockPaymentGateway` |
| `shipping` | Port plus city-aware demo adapter | `ShippingGateway`, `MockShippingGateway` |
| `outbox` | Durable order events and scheduled publishing | `OutboxEvent`, `OutboxPublisher` |
| `common` | Stable error contracts and pagination | `GlobalExceptionHandler`, `PageResponse` |
| `config` | Security, CORS and OpenAPI | `SecurityConfig`, `OpenApiConfig` |

Controllers depend on application services. Application services coordinate repositories and gateway ports. JPA entities contain small state transitions such as `reserve`, `confirm` and `cancel`.

## Checkout invariants

The workflow maintains these invariants:

- one customer can have at most one order for an idempotency key;
- a reused key must carry the same normalized request fingerprint;
- an inactive or missing product cannot be ordered;
- stock never falls below zero;
- the price and product name on an order item are immutable snapshots;
- only the owner can read or cancel an order;
- a cancelled order restores stock exactly once;
- an order confirmation and its outbox event commit together.

### Idempotency

The API requires an `Idempotency-Key` header between 8 and 100 characters.

1. The key is scoped to the authenticated customer.
2. A SHA-256 fingerprint is produced from sorted items, quantities, delivery fields and the demo payment token.
3. A striped in-process lock serializes same-instance retries until the first transaction commits.
4. A unique constraint on `(customer_id, idempotency_key)` is the final database guard.
5. Matching retries return `200` and the original order; a different request with the same key returns `409`.

The local lock is an optimization, not the distributed source of truth. A multi-instance production version should claim an idempotency record in the database before calling external providers.

### Inventory concurrency

Products are acquired in sorted UUID order with `PESSIMISTIC_WRITE` locks. Sorting makes lock acquisition deterministic and reduces deadlock risk when a cart contains several products. The entity checks availability and stock before decrementing it.

Cancellation locks the order and then the referenced products before releasing quantities. Repeating cancellation returns the already cancelled state without another refund or stock increment.

## Failure and compensation matrix

| Failure point | Database effect | External compensation | API result |
| --- | --- | --- | --- |
| Validation or missing product | No transaction changes | None | `400` or `404` |
| Insufficient stock | Transaction rolls back | None | `422 INSUFFICIENT_STOCK` |
| Payment declined | Transaction rolls back, stock restored | None because authorization did not complete | `422 PAYMENT_DECLINED` |
| Delivery unavailable | Transaction rolls back, stock restored | Refund completed authorization | `422 DELIVERY_UNAVAILABLE` |
| Failure after delivery scheduling | Transaction rolls back | Cancel shipment and refund payment | Error response |
| Customer cancellation | Order becomes cancelled, stock restored, outbox event added | Cancel shipment and refund payment | `200` cancelled order |

The mock gateways are idempotent so repeated refund/cancel calls are safe. A real provider integration would persist provider idempotency keys and process long-running compensation asynchronously.

## Transactional outbox

`ORDER_CONFIRMED` and `ORDER_CANCELLED` are stored in `outbox_events` inside the order transaction. A scheduler loads pending rows, publishes them through the current demo logger and marks them as published.

This avoids the classic dual-write gap where an order commits but its event disappears. For multiple production instances, the publisher should add row claiming (`FOR UPDATE SKIP LOCKED`), retry backoff and a dead-letter state.

## Security model

- passwords are hashed with BCrypt cost 12;
- JWTs use a configurable HMAC secret with a minimum length check;
- APIs are stateless and CSRF is disabled for bearer-token calls;
- public access is limited to login, registration, product reads, health and OpenAPI;
- `/api/v1/admin/**` requires `ADMIN`;
- all order queries include the authenticated customer ID;
- validation errors and authentication failures use stable problem JSON without leaking credentials.

The local demo secret and passwords must be replaced through environment variables outside local development.

## Data model

```mermaid
erDiagram
    USER_ACCOUNTS ||--o{ CUSTOMER_ORDERS : places
    CUSTOMER_ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : snapshots
    CUSTOMER_ORDERS ||--o{ OUTBOX_EVENTS : produces

    USER_ACCOUNTS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar role
    }
    PRODUCTS {
        uuid id PK
        varchar sku UK
        numeric price
        int stock
        bigint version
    }
    CUSTOMER_ORDERS {
        uuid id PK
        uuid customer_id FK
        varchar idempotency_key UK
        varchar request_fingerprint
        varchar status
        numeric total
        bigint version
    }
    ORDER_ITEMS {
        uuid id PK
        uuid order_id FK
        uuid product_id FK
        numeric unit_price
        int quantity
    }
    OUTBOX_EVENTS {
        uuid id PK
        uuid aggregate_id
        varchar event_type
        varchar status
    }
```

Flyway owns the schema. Hibernate runs with `ddl-auto=validate`, so entity/schema drift fails at startup instead of silently changing a database.

## Testing layers

```mermaid
flowchart TB
    A[Component and API-client tests] --> B[HTTP tests on random ports]
    B --> C[Concurrent checkout and compensation scenarios]
    C --> D[PostgreSQL Testcontainers migration test]
    D --> E[Container image builds in CI]
```

H2 keeps the ordinary feedback loop fast. The optional PostgreSQL integration test guards database-specific behavior without forcing every local contributor to run Docker.
