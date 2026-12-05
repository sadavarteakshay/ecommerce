package com.ecommerce.order.clients;

/** What order-service needs to know about a payment in payment-service. */
public record PaymentInfo(String status, String paymentUrl) {
}
