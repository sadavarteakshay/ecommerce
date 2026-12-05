package com.ecommerce.order.clients;

import java.util.Optional;

/** Lookup of products in product-service. An interface so tests can use a fake. */
public interface ProductCatalog {

    /** @return the product, or empty when product-service says it does not exist */
    Optional<ProductInfo> findById(String productId);
}
