package com.ecommerce.product.dtos;

import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Shape of a product as returned by fakestoreapi.com. */
@Getter
@Setter
@NoArgsConstructor
public class FakeStoreProductDto {
    private String id;
    private String title;
    private String description;
    private double price;
    private String image;
    private String category;

    public Product toProduct() {
        Product product = new Product();
        product.setId(id);
        product.setTitle(title);
        product.setDescription(description);
        product.setPrice(price);
        product.setImage(image);
        if (category != null) {
            Category c = new Category();
            c.setName(category);
            product.setCategory(c);
        }
        return product;
    }
}
