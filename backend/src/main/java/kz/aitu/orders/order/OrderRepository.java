package kz.aitu.orders.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {
    @EntityGraph(attributePaths = {"items", "items.product", "customer"})
    @Query("""
            select order from CustomerOrder order
            where order.customer.id = :customerId and order.idempotencyKey = :idempotencyKey
            """)
    Optional<CustomerOrder> findReplay(
            @Param("customerId") UUID customerId,
            @Param("idempotencyKey") String idempotencyKey);

    @EntityGraph(attributePaths = {"items", "items.product", "customer"})
    @Query("select order from CustomerOrder order where order.id = :id and order.customer.id = :customerId")
    Optional<CustomerOrder> findOwnedOrder(@Param("id") UUID id, @Param("customerId") UUID customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"items", "items.product", "customer"})
    @Query("select order from CustomerOrder order where order.id = :id and order.customer.id = :customerId")
    Optional<CustomerOrder> findOwnedOrderForUpdate(@Param("id") UUID id, @Param("customerId") UUID customerId);

    @Query("select order from CustomerOrder order where order.customer.id = :customerId")
    Page<CustomerOrder> findHistory(@Param("customerId") UUID customerId, Pageable pageable);
}

