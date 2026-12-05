package com.ecommerce.payment.services;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Webhooks can be lost (downtime, network). This job asks Stripe about payments that are still PENDING
 * after a while, so an order never stays unpaid forever when the customer actually paid.
 */
@Component
@ConditionalOnProperty(name = "payments.pending-check.enabled", havingValue = "true", matchIfMissing = true)
public class PendingPaymentChecker {

    private static final Logger log = LoggerFactory.getLogger(PendingPaymentChecker.class);

    private final PaymentRepository paymentRepository;
    private final PaymentGateway gateway;
    private final PaymentService paymentService;
    private final long minAgeMinutes;

    public PendingPaymentChecker(PaymentRepository paymentRepository, PaymentGateway gateway,
                                 PaymentService paymentService,
                                 @Value("${payments.pending-check.min-age-minutes:10}") long minAgeMinutes) {
        this.paymentRepository = paymentRepository;
        this.gateway = gateway;
        this.paymentService = paymentService;
        this.minAgeMinutes = minAgeMinutes;
    }

    @Scheduled(fixedDelayString = "${payments.pending-check.interval-ms:300000}",
            initialDelayString = "${payments.pending-check.interval-ms:300000}")
    public void run() {
        checkPendingPayments();
    }

    /** @return how many payments were moved to a final status */
    public int checkPendingPayments() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minAgeMinutes);
        int updated = 0;
        for (PaymentEntity payment : paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, cutoff)) {
            try {
                CheckoutOutcome outcome = gateway.fetchOutcome(payment.getProviderReference());
                PaymentStatus target = switch (outcome) {
                    case PAID -> PaymentStatus.SUCCEEDED;
                    case EXPIRED -> PaymentStatus.EXPIRED;
                    case STILL_OPEN -> null;
                };
                if (target != null && paymentService.updateStatus(payment.getProviderReference(), target)) {
                    updated++;
                }
            } catch (RuntimeException e) {
                // one bad payment must not stop the others; it will be tried again on the next run
                log.warn("Could not check payment {}: {}", payment.getId(), e.getMessage());
            }
        }
        if (updated > 0) {
            log.info("Pending payment check updated {} payment(s)", updated);
        }
        return updated;
    }
}
