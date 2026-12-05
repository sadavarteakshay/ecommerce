package com.ecommerce.payment.events;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Forwards domain events to Kafka only after the transaction that caused them has committed. */
@Component
public class DomainEventRelay {

    private final EventPublisher publisher;
    private final MeterRegistry meterRegistry;

    public DomainEventRelay(EventPublisher publisher, MeterRegistry meterRegistry) {
        this.publisher = publisher;
        this.meterRegistry = meterRegistry;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relay(DomainEvent event) {
        // counted when committed, so it matches what customers did, even if Kafka was down
        meterRegistry.counter("ecommerce.events", "topic", event.topic()).increment();
        publisher.publish(event.topic(), event.key(), event.payload());
    }
}
