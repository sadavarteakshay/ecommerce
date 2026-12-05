package com.ecommerce.product.search;

import com.ecommerce.product.entities.ProductEntity;
import com.ecommerce.product.repositories.ProductRepository;
import com.ecommerce.product.services.ProductMapper;
import com.ecommerce.product.models.Product;
import jakarta.persistence.criteria.JoinType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Search with plain SQL (LIKE) through a JPA Specification. Always available, no extra infrastructure. */
@Service
public class DbProductSearchService implements ProductSearchService {

    private final ProductRepository productRepository;

    public DbProductSearchService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> search(ProductSearchCriteria criteria, Pageable pageable) {
        return productRepository.findAll(toSpecification(criteria), pageable).map(ProductMapper::toModel);
    }

    static Specification<ProductEntity> toSpecification(ProductSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (criteria.text() != null) {
                String like = "%" + escape(criteria.text().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(root.get("description")), like, '\\')));
            }
            if (criteria.category() != null) {
                var category = root.join("category", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(category.get("name")), criteria.category().toLowerCase()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), criteria.maxPrice()));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /** % and _ typed by the user must match literally, not act as wildcards. */
    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
