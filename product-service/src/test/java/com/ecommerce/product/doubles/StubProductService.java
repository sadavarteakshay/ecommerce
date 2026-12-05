package com.ecommerce.product.doubles;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.services.ProductService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

/**
 * STUB: returns canned answers and ignores its input. It has no logic and records nothing,
 * it only exists so the code under test has something to call.
 */
public class StubProductService implements ProductService {

    private final Product cannedProduct;

    public StubProductService(Product cannedProduct) {
        this.cannedProduct = cannedProduct;
    }

    @Override
    public List<Product> getAllProducts() {
        return List.of(cannedProduct);
    }

    @Override
    public Page<Product> getProducts(Pageable pageable) {
        return new PageImpl<>(List.of(cannedProduct), pageable, 1);
    }

    @Override
    public Optional<Product> getProductById(String id) {
        return Optional.of(cannedProduct);
    }

    @Override
    public Product createProduct(ProductRequestDto request) {
        return cannedProduct;
    }

    @Override
    public Optional<Product> replaceProduct(String id, ProductRequestDto request) {
        return Optional.of(cannedProduct);
    }

    @Override
    public Optional<Product> updateProduct(String id, ProductRequestDto request) {
        return Optional.of(cannedProduct);
    }

    @Override
    public boolean deleteProduct(String id) {
        return true;
    }

    @Override
    public List<String> getAllCategories() {
        return List.of("canned");
    }
}
