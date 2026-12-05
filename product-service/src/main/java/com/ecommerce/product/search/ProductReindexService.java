package com.ecommerce.product.search;

import com.ecommerce.product.repositories.ProductRepository;
import com.ecommerce.product.services.ProductMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.ecommerce.product.entities.ProductEntity;

/** Rebuilds the search index from MySQL, for first-time setup or after Elasticsearch was down. */
@Service
public class ProductReindexService {

    private static final int BATCH = 200;

    private final ProductRepository productRepository;
    private final ProductIndexer indexer;

    public ProductReindexService(ProductRepository productRepository, ProductIndexer indexer) {
        this.productRepository = productRepository;
        this.indexer = indexer;
    }

    public int reindexAll() {
        int count = 0;
        Pageable pageable = PageRequest.of(0, BATCH);
        Page<ProductEntity> page;
        do {
            page = productRepository.findAll(pageable);
            for (ProductEntity entity : page) {
                indexer.index(ProductMapper.toModel(entity));
                count++;
            }
            pageable = page.nextPageable();
        } while (page.hasNext());
        return count;
    }
}
