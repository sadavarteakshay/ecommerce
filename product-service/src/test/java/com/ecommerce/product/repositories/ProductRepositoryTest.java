package com.ecommerce.product.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.product.entities.ProductEntity;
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
}
