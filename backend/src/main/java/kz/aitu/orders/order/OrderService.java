package kz.aitu.orders.order;

import kz.aitu.orders.auth.UserAccount;
import kz.aitu.orders.auth.UserAccountRepository;
import kz.aitu.orders.catalog.Product;
import kz.aitu.orders.catalog.ProductRepository;
import kz.aitu.orders.common.BusinessException;
import kz.aitu.orders.common.ConflictException;
import kz.aitu.orders.common.NotFoundException;
import kz.aitu.orders.order.api.CheckoutItemRequest;
import kz.aitu.orders.order.api.CheckoutRequest;
import kz.aitu.orders.outbox.OutboxEvent;
import kz.aitu.orders.outbox.OutboxRepository;
import kz.aitu.orders.payment.PaymentGateway;
import kz.aitu.orders.shipping.ShippingGateway;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

@Service
public class OrderService {
    private static final int IDEMPOTENCY_LOCK_COUNT = 64;
    private static final DateTimeFormatter ORDER_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final UserAccountRepository accounts;
    private final ProductRepository products;
    private final OrderRepository orders;
    private final PaymentGateway payments;
    private final ShippingGateway shipping;
    private final OutboxRepository outbox;
    private final TransactionTemplate transactions;
    private final ReentrantLock[] idempotencyLocks;

    public OrderService(
            UserAccountRepository accounts,
            ProductRepository products,
            OrderRepository orders,
            PaymentGateway payments,
            ShippingGateway shipping,
            OutboxRepository outbox,
            PlatformTransactionManager transactionManager
    ) {
        this.accounts = accounts;
        this.products = products;
        this.orders = orders;
        this.payments = payments;
        this.shipping = shipping;
        this.outbox = outbox;
        this.transactions = new TransactionTemplate(transactionManager);
        this.idempotencyLocks = IntStream.range(0, IDEMPOTENCY_LOCK_COUNT)
                .mapToObj(ignored -> new ReentrantLock())
                .toArray(ReentrantLock[]::new);
    }

    public CheckoutResult checkout(String subject, String idempotencyKey, CheckoutRequest request) {
        UUID customerId = authenticatedUserId(subject);
        String normalizedKey = idempotencyKey.strip();
        validateUniqueProducts(request.items());
        String fingerprint = fingerprint(request);
        ReentrantLock lock = lockFor(customerId, normalizedKey);

        lock.lock();
        try {
            CheckoutResult result = transactions.execute(status ->
                    checkoutInTransaction(customerId, normalizedKey, fingerprint, request));
            return Objects.requireNonNull(result, "Checkout transaction returned no result");
        } finally {
            lock.unlock();
        }
    }

    @Transactional(readOnly = true)
    public Page<CustomerOrder> history(String subject, int page, int size) {
        UUID customerId = authenticatedUserId(subject);
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt")));
        Page<CustomerOrder> history = orders.findHistory(customerId, pageRequest);
        history.forEach(order -> order.getItems().size());
        return history;
    }

    @Transactional(readOnly = true)
    public CustomerOrder get(String subject, UUID orderId) {
        return orders.findOwnedOrder(orderId, authenticatedUserId(subject))
                .orElseThrow(() -> new NotFoundException("Order", orderId));
    }

    @Transactional
    public CustomerOrder cancel(String subject, UUID orderId) {
        UUID customerId = authenticatedUserId(subject);
        CustomerOrder order = orders.findOwnedOrderForUpdate(orderId, customerId)
                .orElseThrow(() -> new NotFoundException("Order", orderId));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return order;
        }
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BusinessException("ORDER_NOT_CANCELLABLE", "Only a confirmed order can be cancelled");
        }

        payments.refund(order.getPaymentReference());
        shipping.cancel(order.getTrackingNumber());
        for (OrderItem item : order.getItems()) {
            Product product = products.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new NotFoundException("Product", item.getProduct().getId()));
            product.release(item.getQuantity());
        }
        order.cancel();
        outbox.save(new OutboxEvent(order.getId(), "ORDER_CANCELLED", eventPayload(order)));
        return order;
    }

    private CheckoutResult checkoutInTransaction(
            UUID customerId,
            String idempotencyKey,
            String fingerprint,
            CheckoutRequest request
    ) {
        CustomerOrder replay = orders.findReplay(customerId, idempotencyKey).orElse(null);
        if (replay != null) {
            if (!replay.getRequestFingerprint().equals(fingerprint)) {
                throw new ConflictException("This idempotency key was already used for a different checkout");
            }
            return new CheckoutResult(replay, true);
        }

        UserAccount customer = accounts.findById(customerId)
                .orElseThrow(() -> new NotFoundException("User", customerId));
        CustomerOrder order = new CustomerOrder(
                nextOrderNumber(),
                customer,
                idempotencyKey,
                fingerprint,
                request.shippingCity().strip(),
                request.shippingAddress().strip());

        List<CheckoutItemRequest> lockOrder = request.items().stream()
                .sorted(Comparator.comparing(item -> item.productId().toString()))
                .toList();
        for (CheckoutItemRequest item : lockOrder) {
            Product product = products.findByIdForUpdate(item.productId())
                    .filter(Product::isActive)
                    .orElseThrow(() -> new NotFoundException("Product", item.productId()));
            try {
                product.reserve(item.quantity());
            } catch (IllegalStateException exception) {
                throw new BusinessException(
                        "INSUFFICIENT_STOCK",
                        product.getName() + " does not have enough stock");
            }
            order.addItem(product, item.quantity());
        }
        orders.saveAndFlush(order);

        PaymentGateway.Authorization authorization = null;
        ShippingGateway.Shipment shipment = null;
        try {
            authorization = payments.authorize(order.getId(), order.getTotal(), request.paymentToken());
            shipment = shipping.schedule(
                    order.getId(),
                    request.shippingCity(),
                    request.shippingAddress());
            order.confirm(authorization.reference(), shipment.trackingNumber());
            outbox.save(new OutboxEvent(order.getId(), "ORDER_CONFIRMED", eventPayload(order)));
            return new CheckoutResult(order, false);
        } catch (RuntimeException exception) {
            if (shipment != null) {
                shipping.cancel(shipment.trackingNumber());
            }
            if (authorization != null) {
                payments.refund(authorization.reference());
            }
            throw exception;
        }
    }

    private void validateUniqueProducts(List<CheckoutItemRequest> items) {
        Set<UUID> productIds = new HashSet<>();
        for (CheckoutItemRequest item : items) {
            if (!productIds.add(item.productId())) {
                throw new BusinessException(
                        "DUPLICATE_PRODUCT",
                        "Each product can appear only once in a checkout request");
            }
        }
    }

    private String fingerprint(CheckoutRequest request) {
        String items = request.items().stream()
                .sorted(Comparator.comparing(item -> item.productId().toString()))
                .map(item -> item.productId() + ":" + item.quantity())
                .reduce((left, right) -> left + "," + right)
                .orElse("");
        String canonical = items
                + "|" + request.shippingCity().strip().toLowerCase(Locale.ROOT)
                + "|" + request.shippingAddress().strip()
                + "|" + request.paymentToken();
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private ReentrantLock lockFor(UUID customerId, String idempotencyKey) {
        int index = Math.floorMod(Objects.hash(customerId, idempotencyKey), idempotencyLocks.length);
        return idempotencyLocks[index];
    }

    private UUID authenticatedUserId(String subject) {
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException exception) {
            throw new BadCredentialsException("Invalid token subject", exception);
        }
    }

    private String nextOrderNumber() {
        String date = LocalDate.now(ZoneOffset.UTC).format(ORDER_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        return "OF-" + date + "-" + suffix;
    }

    private String eventPayload(CustomerOrder order) {
        return "{\"orderId\":\"" + order.getId()
                + "\",\"orderNumber\":\"" + order.getOrderNumber()
                + "\",\"status\":\"" + order.getStatus() + "\"}";
    }

    public record CheckoutResult(CustomerOrder order, boolean replayed) {
    }
}
