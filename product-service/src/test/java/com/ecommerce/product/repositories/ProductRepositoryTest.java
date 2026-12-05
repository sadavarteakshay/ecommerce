package com.ecommerce.product.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.product.entities.CategoryEntity;
import com.ecommerce.product.entities.ProductEntity;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void savingGeneratesUuidAndAuditTimestamps() {
        ProductEntity product = new ProductEntity();
        product.setTitle("Backpack");
        product.setPrice(109.95);

        ProductEntity saved = productRepository.saveAndFlush(product);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.isDeleted()).isFalse();
    }

    @Test
    void productKeepsItsCategory() {
        CategoryEntity bags = categoryRepository.save(new CategoryEntity("hats"));
        ProductEntity product = new ProductEntity();
        product.setTitle("Backpack");
        product.setCategory(bags);

        ProductEntity saved = productRepository.saveAndFlush(product);

        assertThat(saved.getCategory().getName()).isEqualTo("hats");
    }

    @BeforeEach
    void seed() {
        CategoryEntity bags = categoryRepository.save(new CategoryEntity("bags"));
        CategoryEntity rings = categoryRepository.save(new CategoryEntity("rings"));
        save("Backpack", 100, bags);
        save("Tote Bag", 30, bags);
        save("Gold Ring", 500, rings);
        ProductEntity gone = save("Old Bag", 10, bags);
        gone.setDeleted(true);
        productRepository.saveAndFlush(gone);
    }

    private ProductEntity save(String title, double price, CategoryEntity category) {
        ProductEntity p = new ProductEntity();
        p.setTitle(title);
        p.setPrice(price);
        p.setCategory(category);
        return productRepository.saveAndFlush(p);
    }

    @Test
    void derivedQueriesFilterByTitleCategoryAndPrice() {
        assertThat(productRepository.findByTitleContainingIgnoreCase("BA")).hasSize(2);
        assertThat(productRepository.findByCategoryName("rings")).hasSize(1);
        assertThat(productRepository.findByPriceBetween(20, 120)).hasSize(2);
    }

    @Test
    void jpqlReturnsCheapestFirst() {
        List<ProductEntity> result = productRepository.findAffordableInCategory("bags", 150);

        assertThat(result).extracting(ProductEntity::getTitle).containsExactly("Tote Bag", "Backpack");
    }

    @Test
    void nativeQueryHonoursSoftDeleteFlag() {
        assertThat(productRepository.findPricierThanNative(0)).hasSize(3);
    }

    @Test
    void projectionExposesOnlyTitleAndPrice() {
        assertThat(productRepository.findAllProjectedBy())
                .extracting(ProductSummary::getTitle)
                .containsExactlyInAnyOrder("Backpack", "Tote Bag", "Gold Ring");
    }
}
