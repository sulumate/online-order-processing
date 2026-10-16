package kz.aitu.orders.subsystem;

import kz.aitu.orders.model.Customer;
import kz.aitu.orders.model.OrderException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ShippingService {
    private final Set<String> supportedCities;
    private final Map<String, String> shipments = new HashMap<>();

    public ShippingService(Set<String> supportedCities) {
        this.supportedCities = Set.copyOf(supportedCities);
    }

    public String schedule(String orderId, Customer customer) {
        if (orderId == null || orderId.isBlank() || customer == null) {
            throw new IllegalArgumentException("Shipment requires an order ID and customer");
        }
        if (!supportedCities.contains(customer.city())) {
            throw new OrderException("Delivery is unavailable in " + customer.city());
        }
        if (shipments.containsKey(orderId)) {
            throw new OrderException("Shipment already exists for " + orderId);
        }
        String trackingNumber = "SHIP-" + orderId;
        shipments.put(orderId, trackingNumber);
        return trackingNumber;
    }

    public void cancel(String orderId) {
        shipments.remove(orderId);
    }

    public boolean hasShipment(String orderId) {
        return shipments.containsKey(orderId);
    }
}
