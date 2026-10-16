package kz.aitu.orders.model;

import java.util.Locale;

public record Customer(String name, String email, String city, String address) {
    public Customer {
        if (name == null || name.isBlank() || email == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || city == null || city.isBlank() || address == null || address.isBlank()) {
            throw new IllegalArgumentException("Customer requires a name, valid email, city and address");
        }
        name = name.strip();
        email = email.strip().toLowerCase(Locale.ROOT);
        city = city.strip();
        address = address.strip();
    }
}
