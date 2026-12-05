package com.ecommerce.payment.events;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Forwards domain events to Kafka only after the transaction that caused them has committed. */
@Component
public class DomainEventRelay {

    private final EventPublisher publisher;

    public DomainEventRelay(EventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relay(DomainEvent event) {
        publisher.publish(event.topic(), event.key(), event.payload());
    }
}
