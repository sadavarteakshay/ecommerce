package com.ecommerce.product.search;

import com.ecommerce.product.models.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.stereotype.Component;

/**
 * Writes products to Elasticsearch. A failure here must never fail the request that changed MySQL,
 * so errors are logged and the index can be rebuilt with ProductReindexService.
 */
@Component
@ConditionalOnProperty(name = "search.elasticsearch.enabled", havingValue = "true")
public class ElasticsearchProductIndexer implements ProductIndexer {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchProductIndexer.class);

    private final ProductDocumentRepository repository;
    private final ElasticsearchOperations operations;
    private volatile boolean indexReady;

    public ElasticsearchProductIndexer(ProductDocumentRepository repository, ElasticsearchOperations operations) {
        this.repository = repository;
        this.operations = operations;
    }

    /** Creates the index with its mapping on startup; if Elasticsearch is not up yet, it is retried on first write. */
    @EventListener(ApplicationReadyEvent.class)
    public void ensureIndex() {
        prepareIndex();
    }

    private boolean prepareIndex() {
        try {
            IndexOperations indexOps = operations.indexOps(ProductDocument.class);
            if (!indexOps.exists()) {
                indexOps.createWithMapping();
            }
            indexReady = true;
            return true;
        } catch (Exception e) {
            log.warn("Could not prepare the products index yet: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void index(Product product) {
        try {
            if (!indexReady && !prepareIndex()) {
                return;
            }
            repository.save(toDocument(product));
        } catch (Exception e) {
            log.warn("Could not index product {}: {}", product.getId(), e.getMessage());
        }
    }

    @Override
    public void remove(String productId) {
        try {
            repository.deleteById(productId);
        } catch (Exception e) {
            log.warn("Could not remove product {} from the index: {}", productId, e.getMessage());
        }
    }

    static ProductDocument toDocument(Product product) {
        return new ProductDocument(product.getId(), product.getId(), product.getTitle(), product.getDescription(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                product.getPrice(), product.getImage());
    }
}
