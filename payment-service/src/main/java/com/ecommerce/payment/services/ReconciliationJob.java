package com.ecommerce.payment.services;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the reconciliation every night (02:00 server time by default; set RECONCILIATION_CRON to change). */
@Component
@ConditionalOnProperty(name = "payments.reconciliation.enabled", havingValue = "true", matchIfMissing = true)
public class ReconciliationJob {

    private final ReconciliationService reconciliationService;

    public ReconciliationJob(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(cron = "${payments.reconciliation.cron:0 0 2 * * *}")
    public void nightly() {
        reconciliationService.reconcile();
    }
}
