package com.ecommerce.payment.gateway;

import java.math.BigDecimal;

/** The payment provider. An interface so tests (and a different provider) can replace Stripe. */
public interface PaymentGateway {

    CheckoutSession createCheckout(String orderId, BigDecimal amount, String currency, String description);

    /** Asks the provider what happened to a checkout; used when a webhook never arrived. */
    CheckoutOutcome fetchOutcome(String reference);
}
