package com.ecommerce.product.services;

import com.ecommerce.product.dtos.FakeStoreProductDto;
import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/** ProductService that proxies fakestoreapi.com. Replaced by a database-backed one in a later milestone. */
@Service
public class FakeStoreProductService implements ProductService {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public FakeStoreProductService(RestTemplate restTemplate,
                                   @Value("${fakestore.base-url:https://fakestoreapi.com}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    @Override
    public List<Product> getAllProducts() {
        FakeStoreProductDto[] body = restTemplate.getForObject(baseUrl + "/products", FakeStoreProductDto[].class);
        if (body == null) {
            return List.of();
        }
        return Arrays.stream(body).map(FakeStoreProductDto::toProduct).toList();
    }

    @Override
    public Optional<Product> getProductById(String id) {
        FakeStoreProductDto dto = restTemplate.getForObject(baseUrl + "/products/" + id, FakeStoreProductDto.class);
        return Optional.ofNullable(dto).map(FakeStoreProductDto::toProduct);
    }

    @Override
    public Product createProduct(ProductRequestDto request) {
        FakeStoreProductDto dto = restTemplate.postForObject(
                baseUrl + "/products", toFakeStore(request), FakeStoreProductDto.class);
        return dto == null ? null : dto.toProduct();
    }

    @Override
    public Optional<Product> replaceProduct(String id, ProductRequestDto request) {
        if (getProductById(id).isEmpty()) {
            return Optional.empty();
        }
        restTemplate.put(baseUrl + "/products/" + id, toFakeStore(request));
        FakeStoreProductDto replaced = toFakeStore(request);
        replaced.setId(id);
        return Optional.of(replaced.toProduct());
    }

    @Override
    public Optional<Product> updateProduct(String id, ProductRequestDto request) {
        Optional<Product> existing = getProductById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        Product current = existing.get();
        ProductRequestDto merged = new ProductRequestDto(
                request.getTitle() != null ? request.getTitle() : current.getTitle(),
                request.getDescription() != null ? request.getDescription() : current.getDescription(),
                request.getPrice() != null ? request.getPrice() : current.getPrice(),
                request.getImage() != null ? request.getImage() : current.getImage(),
                request.getCategory() != null ? request.getCategory()
                        : (current.getCategory() == null ? null : current.getCategory().getName()));
        return replaceProduct(id, merged);
    }

    @Override
    public boolean deleteProduct(String id) {
        if (getProductById(id).isEmpty()) {
            return false;
        }
        restTemplate.delete(baseUrl + "/products/" + id);
        return true;
    }

    @Override
    public List<String> getAllCategories() {
        String[] body = restTemplate.getForObject(baseUrl + "/products/categories", String[].class);
        return body == null ? List.of() : List.of(body);
    }

    private FakeStoreProductDto toFakeStore(ProductRequestDto request) {
        FakeStoreProductDto dto = new FakeStoreProductDto();
        dto.setTitle(request.getTitle());
        dto.setDescription(request.getDescription());
        dto.setPrice(request.getPrice() == null ? 0 : request.getPrice());
        dto.setImage(request.getImage());
        dto.setCategory(request.getCategory());
        return dto;
    }
}
