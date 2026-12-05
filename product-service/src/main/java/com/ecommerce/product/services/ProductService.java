package com.ecommerce.product.services;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import java.util.List;
import java.util.Optional;

public interface ProductService {

    List<Product> getAllProducts();

    Optional<Product> getProductById(Long id);

    Product createProduct(ProductRequestDto request);

    Optional<Product> replaceProduct(Long id, ProductRequestDto request);

    Optional<Product> updateProduct(Long id, ProductRequestDto request);

    boolean deleteProduct(Long id);

    List<String> getAllCategories();
}
