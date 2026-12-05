package kz.aitu.orders.model;

import java.util.Map;

public record Cart(Map<String, Integer> items) {
    public Cart {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Cart must contain at least one item");
        }
        items.forEach((productId, quantity) -> {
            if (productId == null || productId.isBlank() || quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Cart items require a product ID and positive quantity");
            }
        });
        items = Map.copyOf(items);
    }
}
