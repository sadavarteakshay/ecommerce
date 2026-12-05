package com.ecommerce.product.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.product.entities.CategoryEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void findsCategoryByName() {
        categoryRepository.saveAndFlush(new CategoryEntity("bags"));

        assertThat(categoryRepository.findByName("bags")).isPresent();
        assertThat(categoryRepository.findByName("shoes")).isEmpty();
    }

    @Test
    void duplicateNamesAreRejected() {
        categoryRepository.saveAndFlush(new CategoryEntity("bags"));

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(new CategoryEntity("bags")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void softDeletedCategoryIsInvisible() {
        CategoryEntity category = categoryRepository.saveAndFlush(new CategoryEntity("old"));
        category.setDeleted(true);
        categoryRepository.saveAndFlush(category);
        categoryRepository.flush();

        assertThat(categoryRepository.findByName("old")).isEmpty();
    }

    @Test
    void auditFieldsAreFilledOnInsertAndUpdate() {
        CategoryEntity category = categoryRepository.saveAndFlush(new CategoryEntity("bags"));
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getLastModifiedAt()).isNotNull();

        category.setName("handbags");
        CategoryEntity updated = categoryRepository.saveAndFlush(category);

        assertThat(updated.getLastModifiedAt()).isAfterOrEqualTo(updated.getCreatedAt());
    }
}
