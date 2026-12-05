package kz.aitu.orders.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findTop50ByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
            OutboxStatus status,
            Instant availableAt);
}

