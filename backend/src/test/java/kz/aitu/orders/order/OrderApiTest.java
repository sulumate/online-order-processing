package kz.aitu.orders.order;

import kz.aitu.orders.payment.MockPaymentGateway;
import kz.aitu.orders.shipping.MockShippingGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "orderflow.outbox.publish-delay=PT1H")
class OrderApiTest {
    private static final Pattern TOKEN = Pattern.compile("\\\"accessToken\\\":\\\"([^\\\"]+)\\\"");
    private static final Pattern ORDER_ID = Pattern.compile(
            "\\\"id\\\":\\\"([0-9a-f-]{36})\\\",\\\"orderNumber\\\"");
    private static final Pattern STOCK = Pattern.compile("\\\"stock\\\":(\\d+)");
    private static final Pattern PAYMENT_REFERENCE = Pattern.compile(
            "\\\"paymentReference\\\":\\\"([^\\\"]+)\\\"");
    private static final Pattern TRACKING_NUMBER = Pattern.compile(
            "\\\"trackingNumber\\\":\\\"([^\\\"]+)\\\"");

    private static final UUID KEYBOARD = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID MOUSE = UUID.fromString("10000000-0000-0000-0000-000000000002");
    private static final UUID HEADSET = UUID.fromString("10000000-0000-0000-0000-000000000003");
    private static final UUID LAMP = UUID.fromString("10000000-0000-0000-0000-000000000004");
    private static final UUID SLEEVE = UUID.fromString("10000000-0000-0000-0000-000000000005");
    private static final UUID HUB = UUID.fromString("10000000-0000-0000-0000-000000000006");

    @LocalServerPort
    private int port;

    @Autowired
    private MockPaymentGateway payments;

    @Autowired
    private MockShippingGateway shipping;

    private HttpClient client;
    private String customerToken;

    @BeforeEach
    void logInDemoCustomer() throws Exception {
        client = HttpClient.newHttpClient();
        HttpResponse<String> login = post(
                "/api/v1/auth/login",
                "{\"email\":\"student@orderflow.dev\",\"password\":\"student123\"}",
                null,
                null);
        assertThat(login.statusCode()).isEqualTo(200);
        customerToken = value(TOKEN, login.body());
    }

    @Test
    void createsAnOrderOnceAndReplaysTheOriginalResult() throws Exception {
        int stockBefore = stock(KEYBOARD);
        String key = "checkout-" + UUID.randomUUID();
        String request = checkout(KEYBOARD, 1, "Astana", MockPaymentGateway.SUCCESS_TOKEN);

        HttpResponse<String> first = post("/api/v1/orders", request, customerToken, key);
        HttpResponse<String> replay = post("/api/v1/orders", request, customerToken, key);

        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(first.headers().firstValue("Idempotent-Replayed")).contains("false");
        assertThat(first.body())
                .contains("\"status\":\"CONFIRMED\"")
                .contains("\"paymentStatus\":\"AUTHORIZED\"")
                .contains("\"shipmentStatus\":\"SCHEDULED\"");
        assertThat(replay.statusCode()).isEqualTo(200);
        assertThat(replay.headers().firstValue("Idempotent-Replayed")).contains("true");
        assertThat(value(ORDER_ID, replay.body())).isEqualTo(value(ORDER_ID, first.body()));
        assertThat(stock(KEYBOARD)).isEqualTo(stockBefore - 1);

        HttpResponse<String> keyCollision = post(
                "/api/v1/orders",
                checkout(KEYBOARD, 2, "Astana", MockPaymentGateway.SUCCESS_TOKEN),
                customerToken,
                key);
        assertThat(keyCollision.statusCode()).isEqualTo(409);
        assertThat(keyCollision.body()).contains("RESOURCE_CONFLICT");
    }

    @Test
    void refundsPaymentAndRestoresStockWhenDeliveryCannotBeScheduled() throws Exception {
        int stockBefore = stock(MOUSE);
        int refundsBefore = payments.refundCount();

        HttpResponse<String> response = post(
                "/api/v1/orders",
                checkout(MOUSE, 1, "Karaganda", MockPaymentGateway.SUCCESS_TOKEN),
                customerToken,
                "delivery-failure-" + UUID.randomUUID());

        assertThat(response.statusCode()).isEqualTo(422);
        assertThat(response.body()).contains("DELIVERY_UNAVAILABLE");
        assertThat(stock(MOUSE)).isEqualTo(stockBefore);
        assertThat(payments.refundCount()).isEqualTo(refundsBefore + 1);
    }

    @Test
    void rollsBackReservedStockWhenPaymentIsDeclined() throws Exception {
        int stockBefore = stock(HEADSET);
        int refundsBefore = payments.refundCount();

        HttpResponse<String> response = post(
                "/api/v1/orders",
                checkout(HEADSET, 1, "Aktobe", MockPaymentGateway.DECLINED_TOKEN),
                customerToken,
                "declined-payment-" + UUID.randomUUID());

        assertThat(response.statusCode()).isEqualTo(422);
        assertThat(response.body()).contains("PAYMENT_DECLINED");
        assertThat(stock(HEADSET)).isEqualTo(stockBefore);
        assertThat(payments.refundCount()).isEqualTo(refundsBefore);
    }

    @Test
    void cancellationIsRepeatableAndCompensatesEveryCompletedStep() throws Exception {
        int stockBefore = stock(LAMP);
        HttpResponse<String> created = post(
                "/api/v1/orders",
                checkout(LAMP, 2, "Almaty", MockPaymentGateway.SUCCESS_TOKEN),
                customerToken,
                "cancel-order-" + UUID.randomUUID());
        assertThat(created.statusCode()).isEqualTo(201);

        String orderId = value(ORDER_ID, created.body());
        String paymentReference = value(PAYMENT_REFERENCE, created.body());
        String trackingNumber = value(TRACKING_NUMBER, created.body());
        HttpResponse<String> cancelled = post(
                "/api/v1/orders/" + orderId + "/cancel", "", customerToken, null);
        HttpResponse<String> repeated = post(
                "/api/v1/orders/" + orderId + "/cancel", "", customerToken, null);

        assertThat(cancelled.statusCode()).isEqualTo(200);
        assertThat(cancelled.body())
                .contains("\"status\":\"CANCELLED\"")
                .contains("\"paymentStatus\":\"REFUNDED\"")
                .contains("\"shipmentStatus\":\"CANCELLED\"");
        assertThat(repeated.statusCode()).isEqualTo(200);
        assertThat(stock(LAMP)).isEqualTo(stockBefore);
        assertThat(payments.isRefunded(paymentReference)).isTrue();
        assertThat(shipping.isCancelled(trackingNumber)).isTrue();
    }

    @Test
    void keepsOrderHistoryPrivateToItsOwner() throws Exception {
        HttpResponse<String> created = post(
                "/api/v1/orders",
                checkout(SLEEVE, 1, "Astana", MockPaymentGateway.SUCCESS_TOKEN),
                customerToken,
                "private-order-" + UUID.randomUUID());
        String orderId = value(ORDER_ID, created.body());

        String email = "order-owner-" + UUID.randomUUID() + "@example.com";
        HttpResponse<String> registration = post(
                "/api/v1/auth/register",
                "{\"email\":\"" + email
                        + "\",\"displayName\":\"Second Customer\",\"password\":\"secure123\"}",
                null,
                null);
        String secondToken = value(TOKEN, registration.body());

        HttpResponse<String> hidden = get("/api/v1/orders/" + orderId, secondToken);
        HttpResponse<String> secondHistory = get("/api/v1/orders", secondToken);

        assertThat(hidden.statusCode()).isEqualTo(404);
        assertThat(secondHistory.statusCode()).isEqualTo(200);
        assertThat(secondHistory.body()).contains("\"items\":[]").doesNotContain(orderId);
    }

    @Test
    void serializesConcurrentRetriesForTheSameIdempotencyKey() throws Exception {
        int stockBefore = stock(HUB);
        String key = "concurrent-checkout-" + UUID.randomUUID();
        String request = checkout(HUB, 1, "Aktobe", MockPaymentGateway.SUCCESS_TOKEN);
        List<Callable<HttpResponse<String>>> calls = java.util.stream.IntStream.range(0, 5)
                .mapToObj(ignored -> (Callable<HttpResponse<String>>) () ->
                        post("/api/v1/orders", request, customerToken, key))
                .toList();

        List<HttpResponse<String>> responses;
        try (ExecutorService executor = Executors.newFixedThreadPool(5)) {
            responses = executor.invokeAll(calls).stream().map(future -> {
                try {
                    return future.get();
                } catch (Exception exception) {
                    throw new IllegalStateException(exception);
                }
            }).toList();
        }

        assertThat(responses).extracting(HttpResponse::statusCode)
                .containsExactlyInAnyOrder(201, 200, 200, 200, 200);
        assertThat(responses).extracting(response -> value(ORDER_ID, response.body())).containsOnly(
                value(ORDER_ID, responses.getFirst().body()));
        assertThat(stock(HUB)).isEqualTo(stockBefore - 1);
    }

    private int stock(UUID productId) throws Exception {
        HttpResponse<String> response = get("/api/v1/products/" + productId, null);
        assertThat(response.statusCode()).isEqualTo(200);
        return Integer.parseInt(value(STOCK, response.body()));
    }

    private String checkout(UUID productId, int quantity, String city, String paymentToken) {
        return "{\"items\":[{\"productId\":\"" + productId + "\",\"quantity\":" + quantity
                + "}],\"shippingCity\":\"" + city
                + "\",\"shippingAddress\":\"12 Student Avenue, apartment 8\""
                + ",\"paymentToken\":\"" + paymentToken + "\"}";
    }

    private String value(Pattern pattern, String body) {
        Matcher matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("response matches %s in %s", pattern, body).isTrue();
        return matcher.group(1);
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String token, String idempotencyKey)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
