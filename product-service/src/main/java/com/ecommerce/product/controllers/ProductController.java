package com.ecommerce.product.controllers;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.dtos.ProductResponseDto;
import com.ecommerce.product.services.ProductService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductResponseDto> getAllProducts() {
        return productService.getAllProducts().stream().map(ProductResponseDto::from).toList();
    }

    @GetMapping("/{id}")
    public ProductResponseDto getProductById(@PathVariable Long id) {
        return productService.getProductById(id).map(ProductResponseDto::from).orElse(null);
    }

    @PostMapping
    public ProductResponseDto createProduct(@RequestBody ProductRequestDto request) {
        return ProductResponseDto.from(productService.createProduct(request));
    }

    @PutMapping("/{id}")
    public ProductResponseDto replaceProduct(@PathVariable Long id, @RequestBody ProductRequestDto request) {
        return productService.replaceProduct(id, request).map(ProductResponseDto::from).orElse(null);
    }

    @PatchMapping("/{id}")
    public ProductResponseDto updateProduct(@PathVariable Long id, @RequestBody ProductRequestDto request) {
        return productService.updateProduct(id, request).map(ProductResponseDto::from).orElse(null);
    }

    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
    }

    @GetMapping("/categories")
    public List<String> getAllCategories() {
        return productService.getAllCategories();
    }
}
