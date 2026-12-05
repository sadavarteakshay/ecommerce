package com.ecommerce.payment.exceptions;

/** The payment provider failed or is not configured. Shown as 502. */
public class GatewayException extends RuntimeException {

    public GatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}
