package com.ecommerce.order.entities;

public enum OrderStatus {
    /** Created, waiting for the payment link. */
    CREATED,
    /** A payment link exists and the customer has not paid yet. */
    PENDING_PAYMENT,
    PAID,
    PAYMENT_FAILED,
    CANCELLED
}
