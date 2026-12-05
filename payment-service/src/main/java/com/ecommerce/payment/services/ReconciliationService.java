package com.ecommerce.payment.services;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.entities.ReconciliationReport;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import com.ecommerce.payment.repositories.ReconciliationReportRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Compares our payments with Stripe's records. A PENDING payment that Stripe already settled is fixed
 * (the same safe update the webhook uses). Anything else that disagrees is only reported: money questions
 * such as "Stripe says paid but we say failed" need a person, not an automatic change.
 */
@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final PaymentRepository paymentRepository;
    private final ReconciliationReportRepository reportRepository;
    private final PaymentGateway gateway;
    private final PaymentService paymentService;
    private final long lookbackHours;

    public ReconciliationService(PaymentRepository paymentRepository, ReconciliationReportRepository reportRepository,
                                 PaymentGateway gateway, PaymentService paymentService,
                                 @Value("${payments.reconciliation.lookback-hours:48}") long lookbackHours) {
        this.paymentRepository = paymentRepository;
        this.reportRepository = reportRepository;
        this.gateway = gateway;
        this.paymentService = paymentService;
        this.lookbackHours = lookbackHours;
    }

    public ReconciliationReport reconcile() {
        List<PaymentEntity> payments = paymentRepository.findByCreatedAtAfter(LocalDateTime.now().minusHours(lookbackHours));
        int fixed = 0;
        int mismatches = 0;
        int errors = 0;
        List<String> details = new ArrayList<>();

        for (PaymentEntity payment : payments) {
            CheckoutOutcome stripe;
            try {
                stripe = gateway.fetchOutcome(payment.getProviderReference());
            } catch (RuntimeException e) {
                errors++;
                details.add("order " + payment.getOrderId() + ": could not ask Stripe (" + e.getMessage() + ")");
                continue;
            }
            if (payment.getStatus() == PaymentStatus.PENDING && stripe != CheckoutOutcome.STILL_OPEN) {
                PaymentStatus target = stripe == CheckoutOutcome.PAID ? PaymentStatus.SUCCEEDED : PaymentStatus.EXPIRED;
                if (paymentService.updateStatus(payment.getProviderReference(), target)) {
                    fixed++;
                    details.add("order " + payment.getOrderId() + ": was PENDING, Stripe says " + stripe
                            + ", set to " + target);
                }
            } else if (!consistent(payment.getStatus(), stripe)) {
                mismatches++;
                details.add("MISMATCH order " + payment.getOrderId() + ": we say " + payment.getStatus()
                        + ", Stripe says " + stripe);
            }
        }

        ReconciliationReport report = new ReconciliationReport();
        report.setChecked(payments.size());
        report.setFixed(fixed);
        report.setMismatches(mismatches);
        report.setErrors(errors);
        report.setDetails(String.join("\n", details));
        ReconciliationReport saved = reportRepository.save(report);
        log.info("Reconciliation: checked={} fixed={} mismatches={} errors={}", payments.size(), fixed, mismatches, errors);
        return saved;
    }

    /** What Stripe may say for each status of ours without it being a problem. */
    static boolean consistent(PaymentStatus ours, CheckoutOutcome stripe) {
        return switch (ours) {
            case SUCCEEDED -> stripe == CheckoutOutcome.PAID;
            case PENDING -> stripe == CheckoutOutcome.STILL_OPEN;
            case EXPIRED -> stripe == CheckoutOutcome.EXPIRED;
            case FAILED -> stripe != CheckoutOutcome.PAID;
        };
    }
}
