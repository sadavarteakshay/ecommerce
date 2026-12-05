package com.ecommerce.product.services;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import java.util.List;
import java.util.Optional;

public interface ProductService {

    List<Product> getAllProducts();

    Optional<Product> getProductById(String id);

    Product createProduct(ProductRequestDto request);

    Optional<Product> replaceProduct(String id, ProductRequestDto request);

    Optional<Product> updateProduct(String id, ProductRequestDto request);

    boolean deleteProduct(String id);

    List<String> getAllCategories();
}
