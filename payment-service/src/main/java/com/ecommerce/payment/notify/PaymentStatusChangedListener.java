package com.ecommerce.payment.notify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Runs after the payment status is committed, so order-service is never told about a change that was rolled back.
 * If the call fails the payment stays correct here; order-service also refreshes pending orders itself when read.
 */
@Component
public class PaymentStatusChangedListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentStatusChangedListener.class);

    private final OrderNotifier notifier;

    public PaymentStatusChangedListener(OrderNotifier notifier) {
        this.notifier = notifier;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChanged(PaymentStatusChanged event) {
        try {
            notifier.paymentStatusChanged(event.orderId(), event.status());
        } catch (RuntimeException e) {
            log.warn("Could not tell order-service about order {} ({}): {}", event.orderId(), event.status(),
                    e.getMessage());
        }
    }
}
