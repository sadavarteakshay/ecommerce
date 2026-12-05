package com.ecommerce.payment.gateway;

/** What the payment provider gives back when a checkout is created. */
public record CheckoutSession(String reference, String url) {
}
