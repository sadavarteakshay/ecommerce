package com.ecommerce.product.repositories;

import com.ecommerce.product.entities.ProductEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {

    // Derived queries: Spring Data builds the SQL from the method name.
    List<ProductEntity> findByTitleContainingIgnoreCase(String text);

    List<ProductEntity> findByCategoryName(String categoryName);

    List<ProductEntity> findByPriceBetween(double min, double max);

    // JPQL: written against entities and fields, not tables and columns.
    @Query("select p from ProductEntity p where p.category.name = :category and p.price <= :maxPrice order by p.price")
    List<ProductEntity> findAffordableInCategory(@Param("category") String category,
                                                 @Param("maxPrice") double maxPrice);

    // Native SQL: used here for the (soft delete aware) cheapest-first listing; the entity restriction
    // does not apply to native queries, so the deleted flag is filtered by hand.
    @Query(value = "select * from products where deleted = false and price > :minPrice order by price",
            nativeQuery = true)
    List<ProductEntity> findPricierThanNative(@Param("minPrice") double minPrice);

    // Projection: only title and price are read.
    List<ProductSummary> findAllProjectedBy();
}
