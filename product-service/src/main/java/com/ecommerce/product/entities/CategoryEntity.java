package com.ecommerce.product.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "categories")
@SQLRestriction("deleted = false")
public class CategoryEntity extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;
    // Not mapped as a collection on purpose: the owning side is ProductEntity.category and
    // products are fetched through ProductRepository, which avoids loading huge lists.

    public CategoryEntity(String name) {
        this.name = name;
    }
}
