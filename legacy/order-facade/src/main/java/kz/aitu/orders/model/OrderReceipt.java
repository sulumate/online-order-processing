package kz.aitu.orders.model;

import java.math.BigDecimal;

public record OrderReceipt(String orderId, BigDecimal total, OrderStatus status, String trackingNumber) {
}
