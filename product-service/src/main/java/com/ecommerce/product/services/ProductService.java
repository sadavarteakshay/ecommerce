package com.ecommerce.product.services;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface ProductService {

    List<Product> getAllProducts();

    /** One page of products, sorted as the pageable says. */
    Page<Product> getProducts(Pageable pageable);

    Optional<Product> getProductById(String id);

    Product createProduct(ProductRequestDto request);

    Optional<Product> replaceProduct(String id, ProductRequestDto request);

    Optional<Product> updateProduct(String id, ProductRequestDto request);

    boolean deleteProduct(String id);

    List<String> getAllCategories();
}
