package com.ecommerce.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.product.entities.CategoryEntity;
import com.ecommerce.product.entities.ProductEntity;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.repositories.CategoryRepository;
import com.ecommerce.product.repositories.ProductRepository;
import com.ecommerce.product.services.PageRequests;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DbProductSearchServiceTest {

    @Autowired
    private DbProductSearchService searchService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void seed() {
        CategoryEntity bags = categoryRepository.save(new CategoryEntity("Bags"));
        CategoryEntity rings = categoryRepository.save(new CategoryEntity("Rings"));
        save("Fjallraven Backpack", "Fits a 15 inch laptop", 110, bags);
        save("Tote", "Light 100% cotton bag", 30, bags);
        save("Gold Ring", "Solid gold", 500, rings);
        ProductEntity hidden = save("Hidden Bag", "soft deleted", 10, bags);
        hidden.setDeleted(true);
        productRepository.saveAndFlush(hidden);
    }

    private ProductEntity save(String title, String description, double price, CategoryEntity category) {
        ProductEntity p = new ProductEntity();
        p.setTitle(title);
        p.setDescription(description);
        p.setPrice(price);
        p.setCategory(category);
        return productRepository.saveAndFlush(p);
    }

    private Page<Product> search(String text, String category, Double min, Double max) {
        return searchService.search(new ProductSearchCriteria(text, category, min, max), PageRequest.of(0, 10));
    }

    @Test
    void noFiltersReturnsEveryVisibleProduct() {
        assertThat(search(null, null, null, null).getTotalElements()).isEqualTo(3);
    }

    @Test
    void textMatchesTitleOrDescriptionIgnoringCase() {
        assertThat(search("BACKPACK", null, null, null).getContent()).extracting(Product::getTitle)
                .containsExactly("Fjallraven Backpack");
        assertThat(search("laptop", null, null, null).getTotalElements()).isEqualTo(1);
    }

    @Test
    void categoryFilterIgnoresCase() {
        assertThat(search(null, "bags", null, null).getTotalElements()).isEqualTo(2);
        assertThat(search(null, "RINGS", null, null).getTotalElements()).isEqualTo(1);
    }

    @Test
    void priceRangeIsInclusive() {
        assertThat(search(null, null, 30.0, 110.0).getContent()).extracting(Product::getTitle)
                .containsExactlyInAnyOrder("Tote", "Fjallraven Backpack");
        assertThat(search(null, null, 200.0, null).getTotalElements()).isEqualTo(1);
    }

    @Test
    void filtersCombineWithAnd() {
        assertThat(search("bag", "bags", null, 50.0).getContent()).extracting(Product::getTitle)
                .containsExactly("Tote");
    }

    @Test
    void percentSignIsLiteralNotAWildcard() {
        assertThat(search("100%", null, null, null).getContent()).extracting(Product::getTitle)
                .containsExactly("Tote");
        assertThat(search("%", null, null, null).getTotalElements()).isEqualTo(1);
    }

    @Test
    void softDeletedProductsAreNeverReturned() {
        assertThat(search("hidden", null, null, null).getTotalElements()).isZero();
    }

    @Test
    void searchResultsArePagedAndSorted() {
        Page<Product> page = searchService.search(new ProductSearchCriteria(null, null, null, null),
                PageRequests.of(0, 2, "price,desc"));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).extracting(Product::getTitle).containsExactly("Gold Ring", "Fjallraven Backpack");
    }
}
