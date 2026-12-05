package kz.aitu.orders.payment;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {
    Authorization authorize(UUID orderId, BigDecimal amount, String paymentToken);

    void refund(String reference);

    record Authorization(String reference) {
    }
}

