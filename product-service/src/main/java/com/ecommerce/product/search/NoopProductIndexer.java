package com.ecommerce.product.search;

import com.ecommerce.product.models.Product;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Used when Elasticsearch is switched off. */
@Component
@ConditionalOnProperty(name = "search.elasticsearch.enabled", havingValue = "false", matchIfMissing = true)
public class NoopProductIndexer implements ProductIndexer {

    @Override
    public void index(Product product) {
        // nothing to do
    }

    @Override
    public void remove(String productId) {
        // nothing to do
    }
}
