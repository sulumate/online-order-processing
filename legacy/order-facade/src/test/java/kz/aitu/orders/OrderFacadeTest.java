package kz.aitu.orders;

import kz.aitu.orders.facade.OrderFacade;
import kz.aitu.orders.model.Cart;
import kz.aitu.orders.model.Customer;
import kz.aitu.orders.model.OrderException;
import kz.aitu.orders.model.OrderReceipt;
import kz.aitu.orders.model.OrderStatus;
import kz.aitu.orders.model.Product;
import kz.aitu.orders.subsystem.InventoryService;
import kz.aitu.orders.subsystem.NotificationService;
import kz.aitu.orders.subsystem.PaymentProcessor;
import kz.aitu.orders.subsystem.ShippingService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class OrderFacadeTest {
    public static void main(String[] args) {
        Map<String, Runnable> tests = new LinkedHashMap<>();
        tests.put("Successful order changes stock, balance and notifications", OrderFacadeTest::successfulOrder);
        tests.put("Declined payment releases all reserved stock", OrderFacadeTest::declinedPayment);
        tests.put("Failed delivery refunds payment and releases stock", OrderFacadeTest::failedDelivery);
        tests.put("Insufficient stock does not partially reserve a cart", OrderFacadeTest::insufficientStock);
        tests.put("Unknown product leaves stock and balance unchanged", OrderFacadeTest::unknownProduct);
        tests.put("Unknown payment account releases stock", OrderFacadeTest::unknownAccount);
        tests.put("Cancellation restores all resources and updates status", OrderFacadeTest::cancellation);
        tests.put("Repeated cancellation never refunds twice", OrderFacadeTest::repeatedCancellation);
        tests.put("Unknown orders cannot be read or cancelled", OrderFacadeTest::unknownOrder);
        tests.put("Failed orders are not stored as confirmed orders", OrderFacadeTest::failedOrderNotStored);
        tests.put("Cart protects its contents from external mutation", OrderFacadeTest::immutableCart);
        tests.put("Invalid input is rejected before side effects", OrderFacadeTest::invalidInput);
        tests.put("Subsystems work directly without a facade", OrderFacadeTest::independentSubsystems);
        tests.put("Exact balance is accepted and fully refunded", OrderFacadeTest::exactBalance);
        tests.put("A successful order still works after a failed attempt", OrderFacadeTest::recoveryAfterFailure);
        tests.put("Orders sharing a customer are cancelled independently", OrderFacadeTest::independentOrders);
        int passed = 0;
        for (var test : tests.entrySet()) {
            test.getValue().run();
            System.out.println("PASS: " + test.getKey());
            passed++;
        }
        System.out.println("All " + passed + " tests passed.");
    }

    private static Customer customer() {
        return new Customer("Sulukhan", "sulukhan@example.com", "Astana", "Mangilik El 1");
    }

    private static Cart cart() {
        return new Cart(Map.of("KEYBOARD", 1, "MOUSE", 2));
    }

    private static void successfulOrder() {
        OrderFacade shop = new OrderFacade();
        OrderReceipt receipt = shop.placeOrder(cart(), customer());
        check(receipt.status() == OrderStatus.CONFIRMED, "Order should be confirmed");
        money("27000.00", receipt.total());
        check(receipt.trackingNumber().equals("SHIP-" + receipt.orderId()), "Tracking number missing");
        state(shop, 9, 18, "73000.00");
        check(shop.getOrder(receipt.orderId()).equals(receipt), "Receipt should be retrievable");
        check(shop.notificationsFor(customer().email()).size() == 1, "Confirmation should be stored");
        expect(UnsupportedOperationException.class, () -> shop.notificationsFor(customer().email()).clear());
    }

    private static void declinedPayment() {
        OrderFacade shop = new OrderFacade();
        Customer customer = new Customer("Demo", "lowbalance@example.com", "Astana", "Abay 10");
        expect(OrderException.class, () -> shop.placeOrder(cart(), customer));
        state(shop, 10, 20, "100000.00");
        money("1000.00", shop.balanceOf(customer.email()));
        check(shop.notificationsFor(customer.email()).isEmpty(), "Failed order must not send confirmation");
    }

    private static void failedDelivery() {
        OrderFacade shop = new OrderFacade();
        Customer remote = new Customer("Sulukhan", customer().email(), "Karaganda", "Bukhar Zhyrau 20");
        expect(OrderException.class, () -> shop.placeOrder(cart(), remote));
        state(shop, 10, 20, "100000.00");
        check(shop.notificationsFor(remote.email()).isEmpty(), "Failed delivery must not confirm an order");
    }

    private static void insufficientStock() {
        OrderFacade shop = new OrderFacade();
        Cart unavailable = new Cart(Map.of("KEYBOARD", 1, "MOUSE", 21));
        expect(OrderException.class, () -> shop.placeOrder(unavailable, customer()));
        state(shop, 10, 20, "100000.00");
    }

    private static void unknownProduct() {
        OrderFacade shop = new OrderFacade();
        expect(OrderException.class, () -> shop.placeOrder(new Cart(Map.of("UNKNOWN", 1)), customer()));
        state(shop, 10, 20, "100000.00");
    }

    private static void unknownAccount() {
        OrderFacade shop = new OrderFacade();
        Customer unknown = new Customer("Unknown", "unknown@example.com", "Astana", "Abay 1");
        expect(OrderException.class, () -> shop.placeOrder(cart(), unknown));
        state(shop, 10, 20, "100000.00");
    }

    private static void cancellation() {
        OrderFacade shop = new OrderFacade();
        OrderReceipt receipt = shop.placeOrder(cart(), customer());
        check(shop.cancelOrder(receipt.orderId()).status() == OrderStatus.CANCELLED, "Cancellation missing");
        check(shop.getOrder(receipt.orderId()).status() == OrderStatus.CANCELLED, "Stored status is stale");
        state(shop, 10, 20, "100000.00");
        check(shop.notificationsFor(customer().email()).size() == 2, "Cancellation notification missing");
    }

    private static void repeatedCancellation() {
        OrderFacade shop = new OrderFacade();
        OrderReceipt receipt = shop.placeOrder(cart(), customer());
        OrderReceipt first = shop.cancelOrder(receipt.orderId());
        OrderReceipt second = shop.cancelOrder(receipt.orderId());
        check(first.equals(second), "Cancellation should be idempotent");
        state(shop, 10, 20, "100000.00");
        check(shop.notificationsFor(customer().email()).size() == 2, "Duplicate notification sent");
    }

    private static void unknownOrder() {
        OrderFacade shop = new OrderFacade();
        expect(OrderException.class, () -> shop.getOrder("ORD-9999"));
        expect(OrderException.class, () -> shop.cancelOrder("ORD-9999"));
        state(shop, 10, 20, "100000.00");
    }

    private static void failedOrderNotStored() {
        OrderFacade shop = new OrderFacade();
        expect(OrderException.class, () -> shop.placeOrder(new Cart(Map.of("MOUSE", 21)), customer()));
        expect(OrderException.class, () -> shop.getOrder("ORD-0001"));
    }

    private static void immutableCart() {
        Map<String, Integer> items = new HashMap<>(Map.of("MOUSE", 1));
        Cart cart = new Cart(items);
        items.put("MOUSE", 100);
        check(cart.items().get("MOUSE") == 1, "Cart changed through its input map");
        expect(UnsupportedOperationException.class, () -> cart.items().put("MOUSE", 2));
    }

    private static void invalidInput() {
        expect(IllegalArgumentException.class, () -> new Cart(Map.of()));
        expect(IllegalArgumentException.class, () -> new Cart(Map.of("MOUSE", 0)));
        expect(IllegalArgumentException.class, () -> new Cart(Map.of("MOUSE", -1)));
        expect(IllegalArgumentException.class, () -> new Customer("Demo", "invalid", "Astana", "Abay 1"));
        OrderFacade shop = new OrderFacade();
        expect(IllegalArgumentException.class, () -> shop.placeOrder(null, customer()));
        expect(IllegalArgumentException.class, () -> shop.placeOrder(cart(), null));
        state(shop, 10, 20, "100000.00");
    }

    private static void independentSubsystems() {
        InventoryService inventory = new InventoryService(
                Map.of("BOOK", new Product("BOOK", "Design Patterns", new BigDecimal("5000.00"))),
                Map.of("BOOK", 2));
        PaymentProcessor payments = new PaymentProcessor(Map.of(customer().email(), new BigDecimal("6000.00")));
        ShippingService shipping = new ShippingService(Set.of("Astana"));
        NotificationService notifications = new NotificationService();
        BigDecimal total = inventory.reserve("DIRECT-1", new Cart(Map.of("BOOK", 1)));
        payments.charge("DIRECT-1", customer(), total);
        String tracking = shipping.schedule("DIRECT-1", customer());
        notifications.send(customer(), new OrderReceipt("DIRECT-1", total, OrderStatus.CONFIRMED, tracking));
        check(shipping.hasShipment("DIRECT-1"), "Shipment should exist");
        check(notifications.messagesFor(customer().email()).size() == 1, "Notification should exist");
        shipping.cancel("DIRECT-1");
        payments.refund("DIRECT-1");
        payments.refund("DIRECT-1");
        inventory.release("DIRECT-1");
        inventory.release("DIRECT-1");
        check(!shipping.hasShipment("DIRECT-1"), "Cancelled shipment should be removed");
        check(inventory.availableStock("BOOK") == 2, "Repeated release inflated stock");
        money("6000.00", payments.balanceOf(customer().email()));
    }

    private static void exactBalance() {
        PaymentProcessor payments = new PaymentProcessor(Map.of(customer().email(), new BigDecimal("4500.00")));
        payments.charge("EXACT-1", customer(), new BigDecimal("4500.00"));
        money("0", payments.balanceOf(customer().email()));
        payments.refund("EXACT-1");
        money("4500.00", payments.balanceOf(customer().email()));
    }

    private static void recoveryAfterFailure() {
        OrderFacade shop = new OrderFacade();
        Customer remote = new Customer("Sulukhan", customer().email(), "Karaganda", "Bukhar Zhyrau 20");
        expect(OrderException.class, () -> shop.placeOrder(cart(), remote));
        OrderReceipt receipt = shop.placeOrder(cart(), customer());
        check(receipt.status() == OrderStatus.CONFIRMED, "Shop did not recover after failure");
        state(shop, 9, 18, "73000.00");
    }

    private static void independentOrders() {
        OrderFacade shop = new OrderFacade();
        OrderReceipt first = shop.placeOrder(new Cart(Map.of("MOUSE", 1)), customer());
        OrderReceipt second = shop.placeOrder(new Cart(Map.of("KEYBOARD", 1)), customer());
        check(!first.orderId().equals(second.orderId()), "Order IDs must be unique");
        shop.cancelOrder(first.orderId());
        state(shop, 9, 20, "82000.00");
        check(shop.getOrder(second.orderId()).status() == OrderStatus.CONFIRMED, "Another order was cancelled");
    }

    private static void state(OrderFacade shop, int keyboards, int mice, String balance) {
        check(shop.availableStock("KEYBOARD") == keyboards, "Unexpected keyboard stock");
        check(shop.availableStock("MOUSE") == mice, "Unexpected mouse stock");
        money(balance, shop.balanceOf(customer().email()));
    }

    private static void money(String expected, BigDecimal actual) {
        check(new BigDecimal(expected).compareTo(actual) == 0, "Expected " + expected + ", got " + actual);
    }

    private static void expect(Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            if (expected.isInstance(failure)) {
                return;
            }
            throw new AssertionError("Unexpected exception type", failure);
        }
        throw new AssertionError("Expected " + expected.getSimpleName());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
