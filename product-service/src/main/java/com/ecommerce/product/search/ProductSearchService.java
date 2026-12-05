package com.ecommerce.product.search;

import com.ecommerce.product.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductSearchService {

    Page<Product> search(ProductSearchCriteria criteria, Pageable pageable);
}
