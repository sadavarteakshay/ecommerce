package com.ecommerce.product.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products")
@SQLRestriction("deleted = false")
public class ProductEntity extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    private double price;

    private String image;

    /**
     * Many products belong to one category (many-to-one). The foreign key lives on this side,
     * in products.category_id.
     * LAZY: the category is only loaded when it is read, so listing products does not pay for a join
     * it may not need. (@ManyToOne is EAGER by default; the default for a @OneToMany is LAZY.)
     * No cascade: a category is created or looked up first, never implicitly removed with a product.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private CategoryEntity category;
}
