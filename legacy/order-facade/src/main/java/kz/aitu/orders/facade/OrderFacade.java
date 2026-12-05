package kz.aitu.orders.facade;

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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class OrderFacade {
    private final InventoryService inventory;
    private final PaymentProcessor payments;
    private final ShippingService shipping;
    private final NotificationService notifications;
    private final Map<String, StoredOrder> orders = new HashMap<>();
    private int nextOrderNumber = 1;

    public OrderFacade() {
        inventory = new InventoryService(
                Map.of(
                        "KEYBOARD", new Product("KEYBOARD", "Wireless keyboard", new BigDecimal("18000.00")),
                        "MOUSE", new Product("MOUSE", "Wireless mouse", new BigDecimal("4500.00"))),
                Map.of("KEYBOARD", 10, "MOUSE", 20));
        payments = new PaymentProcessor(Map.of(
                "sulukhan@example.com", new BigDecimal("100000.00"),
                "lowbalance@example.com", new BigDecimal("1000.00")));
        shipping = new ShippingService(Set.of("Astana", "Aktobe", "Almaty"));
        notifications = new NotificationService();
    }

    public OrderReceipt placeOrder(Cart cart, Customer customer) {
        if (cart == null || customer == null) {
            throw new IllegalArgumentException("Cart and customer are required");
        }
        String orderId = String.format(Locale.ROOT, "ORD-%04d", nextOrderNumber++);
        try {
            BigDecimal total = inventory.reserve(orderId, cart);
            payments.charge(orderId, customer, total);
            String trackingNumber = shipping.schedule(orderId, customer);
            OrderReceipt receipt = new OrderReceipt(orderId, total, OrderStatus.CONFIRMED, trackingNumber);
            notifications.send(customer, receipt);
            orders.put(orderId, new StoredOrder(customer, receipt));
            return receipt;
        } catch (OrderException failure) {
            rollback(orderId);
            throw new OrderException("Order " + orderId + " failed: " + failure.getMessage(), failure);
        }
    }

    public OrderReceipt cancelOrder(String orderId) {
        StoredOrder order = requireOrder(orderId);
        if (order.receipt().status() == OrderStatus.CANCELLED) {
            return order.receipt();
        }
        rollback(orderId);
        OrderReceipt cancelled = new OrderReceipt(orderId, order.receipt().total(),
                OrderStatus.CANCELLED, order.receipt().trackingNumber());
        notifications.send(order.customer(), cancelled);
        orders.put(orderId, new StoredOrder(order.customer(), cancelled));
        return cancelled;
    }

    public OrderReceipt getOrder(String orderId) {
        return requireOrder(orderId).receipt();
    }

    public int availableStock(String productId) {
        return inventory.availableStock(productId);
    }

    public BigDecimal balanceOf(String email) {
        return payments.balanceOf(email);
    }

    public List<String> notificationsFor(String email) {
        return notifications.messagesFor(email);
    }

    private void rollback(String orderId) {
        shipping.cancel(orderId);
        payments.refund(orderId);
        inventory.release(orderId);
    }

    private StoredOrder requireOrder(String orderId) {
        StoredOrder order = orders.get(orderId);
        if (order == null) {
            throw new OrderException("Order not found: " + orderId);
        }
        return order;
    }

    private record StoredOrder(Customer customer, OrderReceipt receipt) {
    }
}
