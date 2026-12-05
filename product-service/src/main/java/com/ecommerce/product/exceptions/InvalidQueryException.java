package com.ecommerce.product.exceptions;

/** The client asked for something we do not support, such as sorting by an unknown field. */
public class InvalidQueryException extends RuntimeException {

    public InvalidQueryException(String message) {
        super(message);
    }
}
