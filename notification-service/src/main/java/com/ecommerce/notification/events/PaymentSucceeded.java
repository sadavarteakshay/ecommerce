package com.ecommerce.notification.events;

import java.math.BigDecimal;

/** Payload of payment.succeeded (the producer is payment-service). */
public record PaymentSucceeded(String orderId, String userId, BigDecimal amount, String currency) {
}
