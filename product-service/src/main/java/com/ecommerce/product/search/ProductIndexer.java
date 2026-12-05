package com.ecommerce.product.search;

import com.ecommerce.product.models.Product;

/** Keeps the search index in step with the database. */
public interface ProductIndexer {

    void index(Product product);

    void remove(String productId);
}
