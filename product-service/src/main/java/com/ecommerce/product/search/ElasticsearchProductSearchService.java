package com.ecommerce.product.search;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.json.JsonData;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

/**
 * Full-text search in Elasticsearch: typo tolerant, title matches rank above description matches.
 * If Elasticsearch cannot answer, the request is served from MySQL instead, so search never goes down with it.
 */
@Service
@Primary
@ConditionalOnProperty(name = "search.elasticsearch.enabled", havingValue = "true")
public class ElasticsearchProductSearchService implements ProductSearchService {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchProductSearchService.class);

    private final ElasticsearchOperations operations;
    private final DbProductSearchService fallback;

    public ElasticsearchProductSearchService(ElasticsearchOperations operations, DbProductSearchService fallback) {
        this.operations = operations;
        this.fallback = fallback;
    }

    @Override
    public Page<Product> search(ProductSearchCriteria criteria, Pageable pageable) {
        try {
            SearchHits<ProductDocument> hits = operations.search(buildQuery(criteria, pageable), ProductDocument.class);
            var products = hits.getSearchHits().stream().map(SearchHit::getContent)
                    .map(ElasticsearchProductSearchService::toProduct).toList();
            return new PageImpl<>(products, pageable, hits.getTotalHits());
        } catch (Exception e) {
            log.warn("Elasticsearch search failed, using the database instead: {}", e.getMessage());
            return fallback.search(criteria, pageable);
        }
    }

    static NativeQuery buildQuery(ProductSearchCriteria criteria, Pageable pageable) {
        NativeQueryBuilder builder = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> {
                    if (criteria.text() != null) {
                        bool.must(m -> m.multiMatch(mm -> mm
                                .query(criteria.text())
                                .fields("title^3", "description")
                                .fuzziness("AUTO")));
                    }
                    if (criteria.category() != null) {
                        bool.filter(f -> f.term(t -> t
                                .field("category").value(criteria.category()).caseInsensitive(true)));
                    }
                    if (criteria.minPrice() != null || criteria.maxPrice() != null) {
                        bool.filter(f -> f.range(r -> {
                            r.field("price");
                            if (criteria.minPrice() != null) {
                                r.gte(JsonData.of(criteria.minPrice()));
                            }
                            if (criteria.maxPrice() != null) {
                                r.lte(JsonData.of(criteria.maxPrice()));
                            }
                            return r;
                        }));
                    }
                    return bool;
                }))
                // paging only; sorting is added below because sortable fields live under different names in the index
                .withPageable(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));

        for (Sort.Order order : pageable.getSort()) {
            String field = switch (order.getProperty()) {
                case "title" -> "title.keyword";
                case "id" -> "productId";
                default -> order.getProperty();
            };
            SortOrder direction = order.isAscending() ? SortOrder.Asc : SortOrder.Desc;
            builder.withSort(s -> s.field(f -> f.field(field).order(direction)));
        }
        return builder.build();
    }

    private static Product toProduct(ProductDocument doc) {
        Category category = doc.getCategory() == null ? null : new Category(null, doc.getCategory());
        return new Product(doc.getId(), doc.getTitle(), doc.getDescription(), doc.getPrice(), doc.getImage(), category);
    }
}
