package kz.aitu.orders.payment;

import kz.aitu.orders.common.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class MockPaymentGateway implements PaymentGateway {
    public static final String SUCCESS_TOKEN = "tok_demo_success";
    public static final String DECLINED_TOKEN = "tok_demo_declined";

    private final Map<String, State> payments = new ConcurrentHashMap<>();
    private final AtomicInteger refunds = new AtomicInteger();

    @Override
    public Authorization authorize(UUID orderId, BigDecimal amount, String paymentToken) {
        if (DECLINED_TOKEN.equals(paymentToken)) {
            throw new BusinessException("PAYMENT_DECLINED", "The demo payment gateway declined this payment");
        }
        if (!SUCCESS_TOKEN.equals(paymentToken)) {
            throw new BusinessException("PAYMENT_TOKEN_INVALID", "Use one of the documented demo payment tokens");
        }
        String reference = "PAY-" + orderId.toString().replace("-", "").substring(0, 16).toUpperCase();
        payments.putIfAbsent(reference, new State(amount, false));
        return new Authorization(reference);
    }

    @Override
    public void refund(String reference) {
        if (reference == null) {
            return;
        }
        payments.computeIfPresent(reference, (ignored, current) -> {
            if (!current.refunded()) {
                refunds.incrementAndGet();
            }
            return new State(current.amount(), true);
        });
    }

    public boolean isRefunded(String reference) {
        State state = payments.get(reference);
        return state != null && state.refunded();
    }

    public int refundCount() {
        return refunds.get();
    }

    private record State(BigDecimal amount, boolean refunded) {
    }
}

