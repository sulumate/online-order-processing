# OrderFlow

> A student-built order processing platform that treats retries, stock races and partial failure as first-class problems.

[![Backend verification](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/backend.yml/badge.svg?branch=codex%2Forder-platform)](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/backend.yml)
[![Frontend verification](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/frontend.yml/badge.svg?branch=codex%2Forder-platform)](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/frontend.yml)
[![Container verification](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/containers.yml/badge.svg?branch=codex%2Forder-platform)](https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529/actions/workflows/containers.yml)

OrderFlow grew from a Java Facade-pattern assignment into a full-stack portfolio project. It now has a responsive storefront, JWT accounts, protected catalog operations, an idempotent checkout workflow, transactional inventory, compensating actions, outbox events, database migrations and automated verification.

The original coursework is preserved in [`legacy/order-facade`](legacy/order-facade/README.md). That history is intentional: it shows how a small student project can be questioned, tested and developed into a more realistic system without pretending that the demo gateways are real services.

## Why this project is different

- **A retry is safe.** The same customer and idempotency key return the original order instead of reserving stock twice.
- **Stock changes are serialized.** Products are loaded with a pessimistic database lock during checkout and cancellation.
- **Partial failure is compensated.** If delivery fails after payment authorization, the payment is refunded and the database transaction restores stock.
- **Lifecycle events are durable.** Confirmation and cancellation write an outbox record in the same transaction as the order.
- **Ownership is enforced.** A customer cannot read or cancel another customer's order.
- **The failure paths are visible.** The UI can intentionally select a declined demo payment or unsupported delivery city.
- **The boundaries are honest.** Payments, delivery and event publishing are local simulations, clearly labelled as such.

## Try it in one command

Prerequisite: Docker with the Compose plugin.

```bash
cp .env.example .env
docker compose up --build
```

Open:

- Storefront: [http://localhost:5173](http://localhost:5173)
- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- Health: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- Prometheus metrics: [http://localhost:8080/actuator/prometheus](http://localhost:8080/actuator/prometheus)

Demo customer:

```text
student@orderflow.dev
student123
```

Demo admin:

```text
admin@orderflow.dev
admin12345
```

These accounts are seeded only for local demonstration. Change the passwords or set `SEED_DEMO_USERS=false` outside local development.

## Architecture at a glance

```mermaid
flowchart LR
    UI[React storefront] -->|JSON + JWT| API[Spring Boot API]
    API --> AUTH[Auth module]
    API --> CATALOG[Catalog module]
    API --> ORDERS[Order workflow]
    ORDERS --> PAY[Mock payment adapter]
    ORDERS --> SHIP[Mock shipping adapter]
    AUTH --> DB[(PostgreSQL)]
    CATALOG --> DB
    ORDERS --> DB
    ORDERS --> OUTBOX[Transactional outbox]
    OUTBOX --> LOG[Demo event publisher]
```

Checkout stays inside one application transaction for database work. External demo calls are tracked so completed steps can be compensated if a later step fails.

```mermaid
sequenceDiagram
    actor Customer
    participant API
    participant DB
    participant Payment
    participant Shipping

    Customer->>API: POST /orders + Idempotency-Key
    API->>DB: Find an existing result
    alt Already completed
        DB-->>API: Original order
        API-->>Customer: 200 replayed
    else New checkout
        API->>DB: Lock products and reserve stock
        API->>Payment: Authorize demo payment
        Payment-->>API: Payment reference
        API->>Shipping: Schedule demo delivery
        alt Delivery accepted
            API->>DB: Confirm order + write outbox event
            API-->>Customer: 201 confirmed
        else Delivery rejected
            API->>Payment: Refund authorization
            API->>DB: Roll back order and stock
            API-->>Customer: 422 problem details
        end
    end
```

The detailed design, invariants and trade-offs are in [`docs/architecture.md`](docs/architecture.md).

## Feature map

| Area | What is implemented |
| --- | --- |
| Customer experience | Searchable catalog, persistent cart, responsive checkout, order history, cancellation and status feedback |
| Authentication | Registration, login, BCrypt password hashes, signed JWT access tokens, `CUSTOMER` and `ADMIN` roles |
| Catalog | Public pagination/search and role-protected create, update and restock endpoints |
| Checkout | Request validation, request fingerprint, idempotent replay, concurrent retry serialization and unique database guard |
| Consistency | Pessimistic stock locks, JPA transaction, optimistic order/product versions and compensating gateway calls |
| Events | Transactional outbox records and scheduled demo publisher |
| API quality | Stable DTOs, RFC 9457-style problem responses, Swagger UI and bearer authentication scheme |
| Operations | Flyway migrations, PostgreSQL, H2 fast-test profile, health/readiness, Prometheus and non-root containers |
| Automation | Backend, frontend and container workflows plus Dependabot configuration |

## API surface

| Method | Endpoint | Access | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Public | Create a customer and receive a JWT |
| `POST` | `/api/v1/auth/login` | Public | Exchange credentials for a JWT |
| `GET` | `/api/v1/auth/me` | Authenticated | Read the current account |
| `GET` | `/api/v1/products` | Public | Search and paginate active products |
| `POST` | `/api/v1/admin/products` | Admin | Create a catalog item |
| `PUT` | `/api/v1/admin/products/{id}` | Admin | Edit catalog details |
| `POST` | `/api/v1/admin/products/{id}/stock` | Admin | Add stock |
| `POST` | `/api/v1/orders` | Customer | Run idempotent checkout |
| `GET` | `/api/v1/orders` | Customer | List owned orders |
| `GET` | `/api/v1/orders/{id}` | Customer | Read one owned order |
| `POST` | `/api/v1/orders/{id}/cancel` | Customer | Refund, cancel delivery and restore stock |

Runnable curl examples are in [`docs/api-examples.md`](docs/api-examples.md).

## Local development

Requirements:

- JDK 21 or newer
- Node 24 LTS (see `frontend/.nvmrc`)
- Docker only for PostgreSQL compatibility tests and the container stack

Start the backend with its zero-setup H2 profile:

```bash
./mvnw -pl backend spring-boot:run
```

Start the frontend in another terminal:

```bash
cd frontend
npm ci
npm run dev
```

The Vite development server proxies `/api` to `http://localhost:8080`.

## Verification

```bash
# Backend unit and HTTP integration tests, packaging and optional PostgreSQL IT
./mvnw verify

# Frontend lint, component/API tests and production build
cd frontend
npm run lint
npm run test
npm run build
```

Current automated coverage includes:

- 15 backend tests against real HTTP endpoints and application context;
- concurrent retries that prove five requests create one order;
- payment-decline, delivery-failure, refund, cancellation and owner-isolation paths;
- 6 frontend component and API-client tests;
- 1 PostgreSQL Testcontainers integration test that runs when Docker is available and skips cleanly otherwise.

## Repository layout

```text
backend/                 Spring Boot application and migrations
frontend/                React, TypeScript and responsive design system
docs/                    Architecture, ADRs, API examples and demo guide
legacy/order-facade/     Preserved original coursework
.github/workflows/       Backend, frontend and container verification
compose.yaml             PostgreSQL + backend + frontend stack
```

## Intentional limits

This is a portfolio system, not a claim of operating a commercial store:

- payment authorization and refund are deterministic in-memory adapters;
- shipping supports three demo cities and stores state in memory;
- the outbox publisher logs events instead of sending them to Kafka or RabbitMQ;
- the in-process idempotency lock improves same-instance concurrency, while the database unique constraint remains the cross-instance safety guard;
- there is no hosted production environment or real customer data.

The next production step would replace the mock adapters with sandbox providers, claim outbox rows safely across instances, add refresh-token rotation and run load/chaos tests. These gaps are documented rather than hidden.

## Project decisions

- [ADR 001 — Keep a modular monolith](docs/adr/001-modular-monolith.md)
- [ADR 002 — Use idempotency, compensation and an outbox](docs/adr/002-consistency-strategy.md)
- [Three-minute demo script](docs/demo-script.md)
- [Contributing guide](CONTRIBUTING.md)

Licensed under the [MIT License](LICENSE).
