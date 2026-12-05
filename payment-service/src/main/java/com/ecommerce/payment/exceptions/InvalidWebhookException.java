package com.ecommerce.payment.exceptions;

/** The webhook call was not signed by Stripe (or is malformed). Answered with 400. */
public class InvalidWebhookException extends RuntimeException {

    public InvalidWebhookException(String message, Throwable cause) {
        super(message, cause);
    }
}
