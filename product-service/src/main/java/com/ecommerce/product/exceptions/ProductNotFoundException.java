package com.ecommerce.product.exceptions;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Object id) {
        super("Product with id " + id + " not found");
    }
}
