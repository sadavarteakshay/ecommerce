package com.ecommerce.product.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SelfProductServiceMockTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductIndexer indexer;

    @InjectMocks
    private SelfProductService service;

    private ProductEntity entity(UUID id, String title) {
        ProductEntity e = new ProductEntity();
        e.setId(id);
        e.setTitle(title);
        e.setPrice(10);
        return e;
    }

    @Test
    void getAllMapsEntitiesToModels() {
        UUID id = UUID.randomUUID();
        when(productRepository.findAll()).thenReturn(List.of(entity(id, "Backpack")));

        List<Product> result = service.getAllProducts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(id.toString());
    }

    @Test
    void getByIdReturnsEmptyForGarbageId() {
        assertThat(service.getProductById("nope")).isEmpty();
        verify(productRepository, never()).findById(any());
    }

    @Test
    void createReusesExistingCategory() {
        CategoryEntity bags = new CategoryEntity("bags");
        bags.setId(UUID.randomUUID());
        when(categoryRepository.findByName("bags")).thenReturn(Optional.of(bags));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> {
            ProductEntity saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        Product created = service.createProduct(new ProductRequestDto("Backpack", "d", 5.0, "i", "bags"));

        assertThat(created.getCategory().getName()).isEqualTo("bags");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createMakesNewCategoryWhenMissing() {
        when(categoryRepository.findByName("hats")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(CategoryEntity.class))).thenAnswer(inv -> {
            CategoryEntity c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> {
            ProductEntity saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        service.createProduct(new ProductRequestDto("Cap", null, 5.0, null, "hats"));

        verify(categoryRepository).save(any(CategoryEntity.class));
    }

    @Test
    void deleteSetsSoftDeleteFlag() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.of(entity(id, "Backpack")));

        assertThat(service.deleteProduct(id.toString())).isTrue();

        ArgumentCaptor<ProductEntity> captor = ArgumentCaptor.forClass(ProductEntity.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().isDeleted()).isTrue();
    }

    @Test
    void deleteUnknownReturnsFalse() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThat(service.deleteProduct(id.toString())).isFalse();
        verify(productRepository, never()).save(any());
    }

    @Test
    void createTellsTheIndexer() {
        when(categoryRepository.findByName("hats")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(CategoryEntity.class))).thenAnswer(inv -> {
            CategoryEntity c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> {
            ProductEntity saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        Product created = service.createProduct(new ProductRequestDto("Cap", null, 5.0, null, "hats"));

        verify(indexer).index(created);
    }

    @Test
    void deleteRemovesFromTheIndex() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.of(entity(id, "Backpack")));

        service.deleteProduct(id.toString());

        verify(indexer).remove(id.toString());
    }

    @Test
    void failedDeleteDoesNotTouchTheIndex() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        service.deleteProduct(id.toString());

        verify(indexer, never()).remove(any());
    }
}
