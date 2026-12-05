package com.ecommerce.product.services;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import org.springframework.data.domain.Page;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SelfProductServiceTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private EntityManager entityManager;

    private ProductRequestDto request(String title, String category) {
        return new ProductRequestDto(title, "desc", 10.0, "img", category);
    }

    @Test
    void primaryServiceIsTheDatabaseOne() {
        assertThat(productService).isInstanceOf(SelfProductService.class);
    }

    @Test
    void createThenReadBack() {
        Product created = productService.createProduct(request("Backpack", "bags"));

        Product found = productService.getProductById(created.getId()).orElseThrow();
        assertThat(found.getTitle()).isEqualTo("Backpack");
        assertThat(found.getCategory().getName()).isEqualTo("bags");
        assertThat(productService.getAllCategories()).containsExactly("bags");
    }

    @Test
    void patchChangesOnlyGivenFields() {
        Product created = productService.createProduct(request("Backpack", "bags"));

        Product patched = productService
                .updateProduct(created.getId(), new ProductRequestDto(null, null, 99.0, null, null))
                .orElseThrow();

        assertThat(patched.getPrice()).isEqualTo(99.0);
        assertThat(patched.getTitle()).isEqualTo("Backpack");
    }

    @Test
    void deleteIsSoftAndHidesTheProduct() {
        Product created = productService.createProduct(request("Backpack", "bags"));

        assertThat(productService.deleteProduct(created.getId())).isTrue();
        entityManager.flush();
        entityManager.clear();

        assertThat(productService.getProductById(created.getId())).isEmpty();
        assertThat(productService.getAllProducts()).isEmpty();
    }

    @Test
    void unknownOrInvalidIdIsNotFound() {
        assertThat(productService.getProductById("not-a-uuid")).isEmpty();
        assertThat(productService.deleteProduct("00000000-0000-0000-0000-000000000000")).isFalse();
    }

    @Test
    void pagesAreSlicedAndSorted() {
        for (int i = 1; i <= 5; i++) {
            productService.createProduct(new ProductRequestDto("P" + i, "d", i * 10.0, "i", "bags"));
        }
        entityManager.flush();
        entityManager.clear();

        Page<Product> page = productService.getProducts(PageRequests.of(1, 2, "price,desc"));

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).extracting(Product::getTitle).containsExactly("P3", "P2");
    }
}
