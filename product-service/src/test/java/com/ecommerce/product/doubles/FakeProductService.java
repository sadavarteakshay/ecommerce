package com.ecommerce.product.doubles;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.services.ProductService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * FAKE: a working, in-memory ProductService. Unlike a mock it has real behaviour (state), so tests
 * can create a product and read it back without any stubbing.
 */
public class FakeProductService implements ProductService {

    private final Map<String, Product> store = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public List<Product> getAllProducts() {
        return new ArrayList<>(store.values());
    }

    @Override
    public Page<Product> getProducts(Pageable pageable) {
        List<Product> all = getAllProducts();
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), pageable, all.size());
    }

    @Override
    public Optional<Product> getProductById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Product createProduct(ProductRequestDto request) {
        String id = String.valueOf(sequence.incrementAndGet());
        Product product = new Product(id, request.getTitle(), request.getDescription(),
                request.getPrice() == null ? 0 : request.getPrice(), request.getImage(),
                request.getCategory() == null ? null : new Category(null, request.getCategory()));
        store.put(id, product);
        return product;
    }

    @Override
    public Optional<Product> replaceProduct(String id, ProductRequestDto request) {
        if (!store.containsKey(id)) {
            return Optional.empty();
        }
        Product product = new Product(id, request.getTitle(), request.getDescription(),
                request.getPrice() == null ? 0 : request.getPrice(), request.getImage(),
                request.getCategory() == null ? null : new Category(null, request.getCategory()));
        store.put(id, product);
        return Optional.of(product);
    }

    @Override
    public Optional<Product> updateProduct(String id, ProductRequestDto request) {
        return getProductById(id).map(existing -> {
            if (request.getTitle() != null) {
                existing.setTitle(request.getTitle());
            }
            if (request.getPrice() != null) {
                existing.setPrice(request.getPrice());
            }
            return existing;
        });
    }

    @Override
    public boolean deleteProduct(String id) {
        return store.remove(id) != null;
    }

    @Override
    public List<String> getAllCategories() {
        return store.values().stream()
                .map(p -> p.getCategory() == null ? null : p.getCategory().getName())
                .filter(n -> n != null)
                .distinct()
                .toList();
    }
}
