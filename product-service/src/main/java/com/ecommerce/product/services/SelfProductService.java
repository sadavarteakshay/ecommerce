package com.ecommerce.product.services;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.entities.CategoryEntity;
import com.ecommerce.product.entities.ProductEntity;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.repositories.CategoryRepository;
import com.ecommerce.product.repositories.ProductRepository;
import com.ecommerce.product.search.ProductIndexer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** ProductService backed by our own MySQL database. It wins over the FakeStore one via @Primary. */
@Service
@Primary
@Transactional
public class SelfProductService implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductIndexer indexer;

    public SelfProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
                              ProductIndexer indexer) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.indexer = indexer;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        return productRepository.findAll().stream().map(ProductMapper::toModel).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> getProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(ProductMapper::toModel);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> getProductById(String id) {
        return find(id).map(ProductMapper::toModel);
    }

    @Override
    public Product createProduct(ProductRequestDto request) {
        ProductEntity entity = new ProductEntity();
        apply(entity, request);
        return saved(entity);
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
            return saved(entity);
        });
    }

    @Override
    public Optional<Product> updateProduct(String id, ProductRequestDto request) {
        return find(id).map(entity -> {
            apply(entity, request);
            return saved(entity);
        });
    }

    /** Soft delete: the row stays, the deleted flag hides it from every query. */
    @Override
    public boolean deleteProduct(String id) {
        return find(id).map(entity -> {
            entity.setDeleted(true);
            productRepository.save(entity);
            afterCommit(() -> indexer.remove(entity.getId().toString()));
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

    /** Saves, then tells the search index once the database transaction has really committed. */
    private Product saved(ProductEntity entity) {
        Product product = ProductMapper.toModel(productRepository.save(entity));
        afterCommit(() -> indexer.index(product));
        return product;
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
