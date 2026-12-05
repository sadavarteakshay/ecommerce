package com.ecommerce.order.exceptions;

/** Another service could not answer. Shown to the client as 502. */
public class UpstreamException extends RuntimeException {

    public UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
