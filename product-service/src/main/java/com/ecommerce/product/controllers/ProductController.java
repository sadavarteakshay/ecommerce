package com.ecommerce.product.controllers;

import com.ecommerce.product.dtos.PageResponseDto;
import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.dtos.ProductResponseDto;
import com.ecommerce.product.exceptions.ProductNotFoundException;
import com.ecommerce.product.services.PageRequests;
import com.ecommerce.product.services.ProductService;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /** GET /products?page=0&size=20&sort=price,desc */
    @GetMapping
    public ResponseEntity<PageResponseDto<ProductResponseDto>> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequests.of(page, size, sort);
        return ResponseEntity.ok(PageResponseDto.from(productService.getProducts(pageable), ProductResponseDto::from));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDto> getProductById(@PathVariable String id) {
        return productService.getProductById(id)
                .map(p -> ResponseEntity.ok(ProductResponseDto.from(p)))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @PostMapping
    public ResponseEntity<ProductResponseDto> createProduct(@RequestBody ProductRequestDto request) {
        ProductResponseDto created = ProductResponseDto.from(productService.createProduct(request));
        return ResponseEntity.created(URI.create("/products/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDto> replaceProduct(@PathVariable String id,
                                                             @RequestBody ProductRequestDto request) {
        return productService.replaceProduct(id, request)
                .map(p -> ResponseEntity.ok(ProductResponseDto.from(p)))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductResponseDto> updateProduct(@PathVariable String id,
                                                            @RequestBody ProductRequestDto request) {
        return productService.updateProduct(id, request)
                .map(p -> ResponseEntity.ok(ProductResponseDto.from(p)))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
        if (!productService.deleteProduct(id)) {
            throw new ProductNotFoundException(id);
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getAllCategories() {
        return ResponseEntity.ok(productService.getAllCategories());
    }
}
