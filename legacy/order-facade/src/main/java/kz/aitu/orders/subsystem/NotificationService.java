package kz.aitu.orders.subsystem;

import kz.aitu.orders.model.Customer;
import kz.aitu.orders.model.OrderReceipt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationService {
    private final Map<String, List<String>> outbox = new HashMap<>();

    public void send(Customer customer, OrderReceipt receipt) {
        String message = receipt.orderId() + " " + receipt.status() + ": " + receipt.total() + " KZT";
        outbox.computeIfAbsent(customer.email(), email -> new ArrayList<>()).add(message);
    }

    public List<String> messagesFor(String email) {
        return List.copyOf(outbox.getOrDefault(email, List.of()));
    }
}
