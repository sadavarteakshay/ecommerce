package com.ecommerce.payment.events;

import java.math.BigDecimal;

/** Payload of the payment.succeeded topic. */
public record PaymentSucceeded(String orderId, String userId, BigDecimal amount, String currency) {
}
