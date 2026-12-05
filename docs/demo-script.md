# Three-minute demo script

## 1. Explain the problem (30 seconds)

“OrderFlow started as my Facade-pattern assignment. I kept that version in the repository, then rebuilt it around a question: what happens when checkout is retried or one subsystem fails after another succeeds?”

Open the storefront and point to the four capability cards: idempotency, stock locking, compensation and outbox events.

## 2. Show the happy path (60 seconds)

1. Add one product to the cart.
2. Use the student demo login.
3. Keep `Approve` selected and place the order.
4. Show the order history card with the payment reference and tracking number.
5. Mention that the response came from the real Spring Boot API, not frontend mock data.

## 3. Show a failure path (45 seconds)

Return to the shop, add a product and choose `Simulate decline`. The UI should show a safe error and the stock should remain unchanged.

Alternative: choose `Karaganda (failure demo)`. Payment authorizes first, shipping rejects the city, payment is refunded and the database transaction restores the stock.

## 4. Show cancellation (30 seconds)

Cancel a confirmed order. Point out the three visible results:

- payment becomes refunded;
- delivery becomes cancelled;
- stock is restored.

Clicking cancellation again is safe and does not restore stock twice.

## 5. Close with evidence (15 seconds)

Open GitHub Actions or the test files. Mention the concurrent retry test that sends five requests with one idempotency key and asserts one `201`, four `200` replays and a single stock decrement.

Be explicit that payment, shipping and event delivery are demo adapters. The engineering value is the workflow, invariants, testing and documented path to production providers.
