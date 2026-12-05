package kz.aitu.orders.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class OutboxPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository events;

    public OutboxPublisher(OutboxRepository events) {
        this.events = events;
    }

    @Scheduled(fixedDelayString = "${orderflow.outbox.publish-delay:PT2S}")
    @Transactional
    public void publishPendingEvents() {
        for (OutboxEvent event : events.findTop50ByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
                OutboxStatus.PENDING,
                Instant.now())) {
            LOGGER.info(
                    "Publishing demo event type={} aggregateId={} payload={}",
                    event.getEventType(),
                    event.getAggregateId(),
                    event.getPayload());
            event.markPublished();
        }
    }
}

