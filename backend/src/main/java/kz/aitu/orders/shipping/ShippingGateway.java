package kz.aitu.orders.shipping;

import java.util.UUID;

public interface ShippingGateway {
    Shipment schedule(UUID orderId, String city, String address);

    void cancel(String trackingNumber);

    record Shipment(String trackingNumber) {
    }
}

