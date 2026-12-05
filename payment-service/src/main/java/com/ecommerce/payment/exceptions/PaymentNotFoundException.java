package com.ecommerce.payment.exceptions;

public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(String orderId) {
        super("No payment for order " + orderId);
    }
}
