package com.ecommerce.payment.notify;

import com.ecommerce.payment.entities.PaymentStatus;

/** Published when a payment reaches a final status; handled only after the database change is committed. */
public record PaymentStatusChanged(String orderId, PaymentStatus status) {
}
