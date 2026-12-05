package kz.aitu.orders.model;

import java.math.BigDecimal;

public record Product(String id, String name, BigDecimal price) {
    public Product {
        if (id == null || id.isBlank() || name == null || name.isBlank()
                || price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Product requires an ID, name and positive price");
        }
    }
}
