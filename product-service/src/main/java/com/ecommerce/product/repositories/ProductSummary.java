package com.ecommerce.product.repositories;

/** Interface projection: Spring Data selects only these columns. */
public interface ProductSummary {

    String getTitle();

    double getPrice();
}
