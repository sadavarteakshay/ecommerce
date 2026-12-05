package com.ecommerce.product.services;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.entities.CategoryEntity;
import com.ecommerce.product.entities.ProductEntity;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.repositories.CategoryRepository;
import com.ecommerce.product.repositories.ProductRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ProductService backed by our own MySQL database. It wins over the FakeStore one via @Primary. */
@Service
@Primary
@Transactional
public class SelfProductService implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public SelfProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        return productRepository.findAll().stream().map(this::toModel).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> getProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(this::toModel);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> getProductById(String id) {
        return find(id).map(this::toModel);
    }

    @Override
    public Product createProduct(ProductRequestDto request) {
        ProductEntity entity = new ProductEntity();
        apply(entity, request);
        return toModel(productRepository.save(entity));
    }

    @Override
    public Optional<Product> replaceProduct(String id, ProductRequestDto request) {
        return find(id).map(entity -> {
            entity.setTitle(null);
            entity.setDescription(null);
            entity.setImage(null);
            entity.setPrice(0);
            entity.setCategory(null);
            apply(entity, request);
            return toModel(productRepository.save(entity));
        });
    }

    @Override
    public Optional<Product> updateProduct(String id, ProductRequestDto request) {
        return find(id).map(entity -> {
            apply(entity, request);
            return toModel(productRepository.save(entity));
        });
    }

    /** Soft delete: the row stays, the deleted flag hides it from every query. */
    @Override
    public boolean deleteProduct(String id) {
        return find(id).map(entity -> {
            entity.setDeleted(true);
            productRepository.save(entity);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAllCategories() {
        return categoryRepository.findAll().stream().map(CategoryEntity::getName).toList();
    }

    private Optional<ProductEntity> find(String id) {
        try {
            return productRepository.findById(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Copies only the fields present in the request, so the same method serves create, PUT and PATCH. */
    private void apply(ProductEntity entity, ProductRequestDto request) {
        if (request.getTitle() != null) {
            entity.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            entity.setDescription(request.getDescription());
        }
        if (request.getPrice() != null) {
            entity.setPrice(request.getPrice());
        }
        if (request.getImage() != null) {
            entity.setImage(request.getImage());
        }
        if (request.getCategory() != null) {
            entity.setCategory(categoryRepository.findByName(request.getCategory())
                    .orElseGet(() -> categoryRepository.save(new CategoryEntity(request.getCategory()))));
        }
    }

    private Product toModel(ProductEntity entity) {
        Category category = null;
        if (entity.getCategory() != null) {
            category = new Category(entity.getCategory().getId().toString(), entity.getCategory().getName());
        }
        return new Product(entity.getId().toString(), entity.getTitle(), entity.getDescription(),
                entity.getPrice(), entity.getImage(), category);
    }
}
