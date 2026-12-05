package com.ecommerce.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Checks which indexer bean is wired for each value of search.elasticsearch.enabled. No Elasticsearch needed. */
class ElasticsearchWiringTest {

    @Nested
    @SpringBootTest
    @ActiveProfiles("test")
    class Disabled {

        @Autowired
        private ProductIndexer indexer;

        @Test
        void usesTheNoopIndexerByDefault() {
            assertThat(indexer).isInstanceOf(NoopProductIndexer.class);
        }
    }

    @Nested
    @SpringBootTest(properties = "search.elasticsearch.enabled=true")
    @ActiveProfiles("test")
    class Enabled {

        @Autowired
        private ProductIndexer indexer;

        @Test
        void usesTheElasticsearchIndexerAndStillStartsWithoutAServer() {
            assertThat(indexer).isInstanceOf(ElasticsearchProductIndexer.class);
        }
    }
}
