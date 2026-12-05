package kz.aitu.orders.shipping;

import kz.aitu.orders.common.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockShippingGateway implements ShippingGateway {
    private static final Set<String> SUPPORTED_CITIES = Set.of("astana", "aktobe", "almaty");
    private final Map<String, Boolean> shipments = new ConcurrentHashMap<>();

    @Override
    public Shipment schedule(UUID orderId, String city, String address) {
        if (!SUPPORTED_CITIES.contains(city.strip().toLowerCase(Locale.ROOT))) {
            throw new BusinessException(
                    "DELIVERY_UNAVAILABLE",
                    "Demo delivery is currently available in Astana, Aktobe and Almaty");
        }
        String tracking = "SHIP-" + orderId.toString().replace("-", "").substring(0, 16).toUpperCase();
        shipments.putIfAbsent(tracking, false);
        return new Shipment(tracking);
    }

    @Override
    public void cancel(String trackingNumber) {
        if (trackingNumber != null) {
            shipments.computeIfPresent(trackingNumber, (ignored, cancelled) -> true);
        }
    }

    public boolean isCancelled(String trackingNumber) {
        return Boolean.TRUE.equals(shipments.get(trackingNumber));
    }
}

