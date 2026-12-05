# Online Order Processing Facade

Assignment 4, Software Design Patterns. Sulukhan Aizharykova, SE-2529.

Repository: https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529

A Java 17 console application where `OrderFacade` coordinates stock reservation, payment, delivery and notifications. Business state is stored in memory. Payments debit demo wallet balances; notifications are saved to an in-memory outbox. No external services or dependencies are required.

## Run

Install JDK 17 or newer. From the project directory on macOS or Linux:

```sh
make run
make test
```

Without Make, use these commands in a macOS/Linux terminal:

```sh
mkdir -p out/main out/test
find src/main/java -name '*.java' > out/main-sources.txt
javac --release 17 -d out/main @out/main-sources.txt
java -cp out/main kz.aitu.orders.Main
find src/test/java -name '*.java' > out/test-sources.txt
javac --release 17 -cp out/main -d out/test @out/test-sources.txt
java -cp out/main:out/test kz.aitu.orders.OrderFacadeTest
```

For IntelliJ IDEA, open this directory, select JDK 17 or newer, mark `src/main/java` as Sources Root and `src/test/java` as Test Sources Root, and run `Main.main`. The test suite runs through `OrderFacadeTest.main`; JUnit is not required. On Windows, run through IntelliJ or use `;` instead of `:` in the test classpath.

## Demo data

| Product ID | Price in KZT | Initial stock |
| --- | ---: | ---: |
| KEYBOARD | 18000.00 | 10 |
| MOUSE | 4500.00 | 20 |

| Account | Initial balance in KZT |
| --- | ---: |
| sulukhan@example.com | 100000.00 |
| lowbalance@example.com | 1000.00 |

Supported delivery cities are `Astana`, `Aktobe` and `Almaty` with exact spelling. Every new `OrderFacade` instance starts with fresh demo data.

The client demonstrates a successful 27000 KZT order, declined payment, an unsupported delivery destination, cancellation and repeated cancellation. Successful checkout changes stock to 9 keyboards and 18 mice and debits the customer's balance to 73000 KZT. Cancelling it restores the original stock and balance.

## Design

| Component | Responsibility |
| --- | --- |
| `Main` | Calls only the facade and domain value objects |
| `OrderFacade` | Coordinates checkout, cancellation, compensation and simple queries |
| `InventoryService` | Validates the whole cart, calculates its total and reserves or releases stock |
| `PaymentProcessor` | Checks funds, debits demo wallets and refunds each charge at most once |
| `ShippingService` | Validates supported cities and creates or cancels shipments |
| `NotificationService` | Stores confirmation and cancellation messages in an outbox |

The main API consists of `placeOrder(cart, customer)` and `cancelOrder(orderId)`. Read methods return order receipts, stock counts, balances and messages. No public method exposes subsystem instances. Subsystems have no references to the facade; the direct-use test demonstrates that advanced clients can use them independently.

Checkout order is reserve stock, charge payment, schedule shipping, send confirmation and store the order. On a business failure, compensation runs in reverse: cancel shipping, refund payment, release stock. Compensation methods tolerate missing or already-released resources. Failed attempts consume an order number but are not stored as confirmed orders. Cancelled receipts retain the historical tracking number.

## Verification

`make test` runs 16 behavior tests covering successful checkout, payment and delivery failures, atomic reservation of all cart items, unknown products/accounts/orders, invalid input, cancellation, repeated compensation, immutability, independent subsystem use and recovery after failure. Test failures terminate the process with a nonzero exit code.

Validation here used JDK 25.0.1 with `javac --release 17 -Xlint:all -Werror`. Generated class files target Java 17 (major version 61). A separate JDK 17 runtime was not available for execution. The code uses only Java 17 APIs and no preview features.

The included `.github/workflows/java17.yml` installs Temurin JDK 17 and runs the same tests and demonstration on pushes to `main`, pull requests and manual workflow runs. Its first hosted result will be available after the repository is uploaded.

## Scope

This is a single-process, sequential classroom simulation. It has no database, authentication, real payment gateway, email transport or protection against concurrent requests. Each successful order can be cancelled before any real dispatch is modeled. In-memory compensation cannot recover from a process crash. Real remote refunds or notification failures would require durable transaction state and retry handling.

## Documents

- `docs/Order_Facade_Report.docx` and `docs/Order_Facade_Report.pdf`: report with UML and six annotated Clean Code excerpts.
- `docs/uml-class-diagram.png`, `.svg` and `.puml`: diagram image, vector image and editable PlantUML source.
- `docs/DEFENSE_RU.md`: explanation, live demo plan and likely defense questions.
- `docs/verification.txt`: captured test and demo output.
- `docs/GITHUB_UPLOAD_RU.md`: upload instructions that preserve existing commits.

The GitHub URL is already included in the report. The local `origin` remote is configured for the repository above; use the upload instructions to publish the prepared commits.
