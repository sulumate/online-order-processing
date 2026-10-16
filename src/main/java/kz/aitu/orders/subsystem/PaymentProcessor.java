package kz.aitu.orders.subsystem;

import kz.aitu.orders.model.Customer;
import kz.aitu.orders.model.OrderException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class PaymentProcessor {
    private final Map<String, BigDecimal> balances;
    private final Map<String, Payment> payments = new HashMap<>();

    public PaymentProcessor(Map<String, BigDecimal> balances) {
        if (balances == null) {
            throw new IllegalArgumentException("Balances are required");
        }
        balances.forEach((email, balance) -> {
            if (email == null || email.isBlank() || balance == null || balance.signum() < 0) {
                throw new IllegalArgumentException("Account requires an email and non-negative balance");
            }
        });
        this.balances = new HashMap<>(balances);
    }

    public void charge(String orderId, Customer customer, BigDecimal amount) {
        if (orderId == null || orderId.isBlank() || customer == null || amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Payment requires an order ID, customer and positive amount");
        }
        if (payments.containsKey(orderId)) {
            throw new OrderException("Payment already exists for " + orderId);
        }
        BigDecimal balance = balanceOf(customer.email());
        if (balance.compareTo(amount) < 0) {
            throw new OrderException("Payment declined: insufficient balance");
        }
        balances.put(customer.email(), balance.subtract(amount));
        payments.put(orderId, new Payment(customer.email(), amount));
    }

    public void refund(String orderId) {
        Payment payment = payments.remove(orderId);
        if (payment != null) {
            balances.compute(payment.email(), (email, balance) -> balance.add(payment.amount()));
        }
    }

    public BigDecimal balanceOf(String email) {
        BigDecimal balance = balances.get(email);
        if (balance == null) {
            throw new OrderException("Payment account not found: " + email);
        }
        return balance;
    }

    private record Payment(String email, BigDecimal amount) {
    }
}
