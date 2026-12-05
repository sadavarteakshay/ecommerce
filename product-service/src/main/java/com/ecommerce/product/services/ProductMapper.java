package com.ecommerce.product.services;

import com.ecommerce.product.entities.ProductEntity;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toModel(ProductEntity entity) {
        Category category = null;
        if (entity.getCategory() != null) {
            category = new Category(entity.getCategory().getId().toString(), entity.getCategory().getName());
        }
        return new Product(entity.getId().toString(), entity.getTitle(), entity.getDescription(),
                entity.getPrice(), entity.getImage(), category);
    }
}
