package com.ecommerce.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.product.models.Product;
import com.ecommerce.product.services.PageRequests;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

@ExtendWith(MockitoExtension.class)
class ElasticsearchProductSearchServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private DbProductSearchService fallback;

    @InjectMocks
    private ElasticsearchProductSearchService service;

    private static final Pageable FIRST_PAGE = PageRequest.of(0, 10);

    @SuppressWarnings("unchecked")
    private SearchHits<ProductDocument> hitsOf(long total, ProductDocument... docs) {
        List<SearchHit<ProductDocument>> list = new java.util.ArrayList<>();
        for (ProductDocument d : docs) {
            SearchHit<ProductDocument> hit = org.mockito.Mockito.mock(SearchHit.class);
            when(hit.getContent()).thenReturn(d);
            list.add(hit);
        }
        SearchHits<ProductDocument> hits = org.mockito.Mockito.mock(SearchHits.class);
        when(hits.getSearchHits()).thenReturn(list);
        when(hits.getTotalHits()).thenReturn(total);
        return hits;
    }

    @Test
    void hitsAreMappedToProductsAndKeepTheTotal() {
        ProductDocument doc = new ProductDocument("1", "1", "Backpack", "A bag", "bags", 99.0, "img");
        SearchHits<ProductDocument> hits = hitsOf(25, doc);
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class))).thenReturn(hits);

        Page<Product> page = service.search(new ProductSearchCriteria("bag", null, null, null), FIRST_PAGE);

        assertThat(page.getTotalElements()).isEqualTo(25);
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getTitle()).isEqualTo("Backpack");
        assertThat(page.getContent().get(0).getCategory().getName()).isEqualTo("bags");
        verify(fallback, never()).search(any(), any());
    }

    @Test
    void failuresFallBackToTheDatabase() {
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class)))
                .thenThrow(new RuntimeException("connection refused"));
        ProductSearchCriteria criteria = new ProductSearchCriteria("bag", null, null, null);
        Page<Product> expected = new PageImpl<>(List.of(), FIRST_PAGE, 0);
        when(fallback.search(criteria, FIRST_PAGE)).thenReturn(expected);

        assertThat(service.search(criteria, FIRST_PAGE)).isSameAs(expected);
    }

    private String queryJson(ProductSearchCriteria criteria, Pageable pageable) {
        SearchHits<ProductDocument> hits = hitsOf(0);
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class))).thenReturn(hits);
        service.search(criteria, pageable);
        ArgumentCaptor<NativeQuery> captor = ArgumentCaptor.forClass(NativeQuery.class);
        verify(operations).search(captor.capture(), eq(ProductDocument.class));
        return String.valueOf(captor.getValue().getQuery());
    }

    @Test
    void textBecomesAFuzzyMultiMatchWithTitleBoosted() {
        String json = queryJson(new ProductSearchCriteria("backpak", null, null, null), FIRST_PAGE);

        assertThat(json).contains("multi_match").contains("title^3").contains("description")
                .contains("AUTO").contains("backpak");
    }

    @Test
    void categoryAndPriceBecomeFilters() {
        String json = queryJson(new ProductSearchCriteria(null, "Bags", 10.0, 200.0), FIRST_PAGE);

        assertThat(json).contains("filter").contains("category").contains("Bags").contains("case_insensitive")
                .contains("price").contains("gte").contains("lte").doesNotContain("multi_match");
    }

    @Test
    void sortFieldsAreMappedToSortableIndexFields() {
        SearchHits<ProductDocument> hits = hitsOf(0);
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class))).thenReturn(hits);

        service.search(new ProductSearchCriteria(null, null, null, null), PageRequests.of(2, 5, "title,desc"));

        ArgumentCaptor<NativeQuery> captor = ArgumentCaptor.forClass(NativeQuery.class);
        verify(operations).search(captor.capture(), eq(ProductDocument.class));
        NativeQuery query = captor.getValue();
        assertThat(query.getPageable().getPageNumber()).isEqualTo(2);
        assertThat(query.getPageable().getPageSize()).isEqualTo(5);
        assertThat(String.valueOf(query.getSortOptions())).contains("title.keyword").contains("\"order\":\"desc\"");
    }

    @Test
    void idSortUsesTheProductIdKeyword() {
        NativeQuery query = ElasticsearchProductSearchService.buildQuery(
                new ProductSearchCriteria(null, null, null, null), PageRequests.of(0, 5, "id"));

        assertThat(String.valueOf(query.getSortOptions())).contains("productId");
    }
}
