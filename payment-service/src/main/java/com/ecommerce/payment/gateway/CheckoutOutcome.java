package com.ecommerce.payment.gateway;

/** What the provider says about a checkout right now. */
public enum CheckoutOutcome {
    PAID,
    EXPIRED,
    STILL_OPEN
}
