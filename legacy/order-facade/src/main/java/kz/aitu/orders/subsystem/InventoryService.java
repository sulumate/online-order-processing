package kz.aitu.orders.subsystem;

import kz.aitu.orders.model.Cart;
import kz.aitu.orders.model.OrderException;
import kz.aitu.orders.model.Product;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class InventoryService {
    private final Map<String, Product> catalog;
    private final Map<String, Integer> stock;
    private final Map<String, Map<String, Integer>> reservations = new HashMap<>();

    public InventoryService(Map<String, Product> catalog, Map<String, Integer> stock) {
        if (catalog == null || stock == null || !catalog.keySet().equals(stock.keySet())) {
            throw new IllegalArgumentException("Catalog and stock must contain the same product IDs");
        }
        catalog.forEach((id, product) -> {
            if (product == null || !id.equals(product.id()) || stock.get(id) == null || stock.get(id) < 0) {
                throw new IllegalArgumentException("Invalid catalog or stock entry");
            }
        });
        this.catalog = Map.copyOf(catalog);
        this.stock = new HashMap<>(stock);
    }

    public BigDecimal reserve(String orderId, Cart cart) {
        if (orderId == null || orderId.isBlank() || cart == null) {
            throw new IllegalArgumentException("Reservation requires an order ID and cart");
        }
        if (reservations.containsKey(orderId)) {
            throw new OrderException("Stock is already reserved for " + orderId);
        }
        BigDecimal total = BigDecimal.ZERO;
        for (var item : cart.items().entrySet()) {
            String productId = item.getKey();
            if (availableStock(productId) < item.getValue()) {
                throw new OrderException("Insufficient stock for " + productId);
            }
            total = total.add(catalog.get(productId).price().multiply(BigDecimal.valueOf(item.getValue())));
        }
        cart.items().forEach((id, quantity) -> stock.compute(id, (key, current) -> current - quantity));
        reservations.put(orderId, cart.items());
        return total;
    }

    public void release(String orderId) {
        Map<String, Integer> reserved = reservations.remove(orderId);
        if (reserved != null) {
            reserved.forEach((id, quantity) -> stock.compute(id, (key, current) -> current + quantity));
        }
    }

    public int availableStock(String productId) {
        Integer available = stock.get(productId);
        if (available == null) {
            throw new OrderException("Unknown product: " + productId);
        }
        return available;
    }
}
