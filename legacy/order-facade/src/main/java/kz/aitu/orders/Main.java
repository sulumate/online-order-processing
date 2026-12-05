package kz.aitu.orders;

import kz.aitu.orders.facade.OrderFacade;
import kz.aitu.orders.model.Cart;
import kz.aitu.orders.model.Customer;
import kz.aitu.orders.model.OrderException;
import kz.aitu.orders.model.OrderReceipt;

import java.util.Map;

public class Main {
    public static void main(String[] args) {
        OrderFacade shop = new OrderFacade();
        Customer sulukhan = new Customer("Sulukhan", "sulukhan@example.com", "Astana", "Mangilik El 1");
        Cart cart = new Cart(Map.of("KEYBOARD", 1, "MOUSE", 2));

        System.out.println("1. SUCCESSFUL ORDER");
        OrderReceipt receipt = shop.placeOrder(cart, sulukhan);
        System.out.println(receipt);
        printState(shop, sulukhan.email());

        System.out.println("\n2. PAYMENT DECLINED");
        Customer lowBalance = new Customer("Demo customer", "lowbalance@example.com", "Astana", "Abay 10");
        attemptOrder(shop, cart, lowBalance);
        printState(shop, lowBalance.email());

        System.out.println("\n3. DELIVERY FAILURE WITH REFUND");
        Customer remote = new Customer("Sulukhan", "sulukhan@example.com", "Karaganda", "Bukhar Zhyrau 20");
        attemptOrder(shop, cart, remote);
        printState(shop, remote.email());

        System.out.println("\n4. CANCEL SUCCESSFUL ORDER");
        System.out.println(shop.cancelOrder(receipt.orderId()));
        printState(shop, sulukhan.email());
        shop.notificationsFor(sulukhan.email()).forEach(System.out::println);

        System.out.println("\n5. REPEATED CANCELLATION");
        System.out.println(shop.cancelOrder(receipt.orderId()));
        printState(shop, sulukhan.email());
        System.out.println("Notifications: " + shop.notificationsFor(sulukhan.email()).size());
    }

    private static void attemptOrder(OrderFacade shop, Cart cart, Customer customer) {
        try {
            shop.placeOrder(cart, customer);
        } catch (OrderException failure) {
            System.out.println(failure.getMessage());
        }
    }

    private static void printState(OrderFacade shop, String email) {
        System.out.println("Stock: KEYBOARD=" + shop.availableStock("KEYBOARD")
                + ", MOUSE=" + shop.availableStock("MOUSE"));
        System.out.println("Balance: " + shop.balanceOf(email) + " KZT");
    }
}
