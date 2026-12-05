package com.ecommerce.product.search;

/** Filters for product search. Every field is optional; null means "do not filter on this". */
public record ProductSearchCriteria(String text, String category, Double minPrice, Double maxPrice) {

    public ProductSearchCriteria {
        text = text == null || text.isBlank() ? null : text.trim();
        category = category == null || category.isBlank() ? null : category.trim();
    }
}
