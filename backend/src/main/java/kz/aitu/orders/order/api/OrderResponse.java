package kz.aitu.orders.order.api;

import kz.aitu.orders.order.CustomerOrder;
import kz.aitu.orders.order.OrderStatus;
import kz.aitu.orders.order.PaymentStatus;
import kz.aitu.orders.order.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String orderNumber,
        OrderStatus status,
        BigDecimal total,
        String shippingCity,
        String shippingAddress,
        PaymentStatus paymentStatus,
        String paymentReference,
        ShipmentStatus shipmentStatus,
        String trackingNumber,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public OrderResponse {
        items = List.copyOf(items);
    }

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotal(),
                order.getShippingCity(),
                order.getShippingAddress(),
                order.getPaymentStatus(),
                order.getPaymentReference(),
                order.getShipmentStatus(),
                order.getTrackingNumber(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
