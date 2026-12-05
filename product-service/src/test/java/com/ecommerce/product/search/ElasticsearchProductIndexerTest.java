package com.ecommerce.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;

@ExtendWith(MockitoExtension.class)
class ElasticsearchProductIndexerTest {

    @Mock
    private ProductDocumentRepository repository;

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private IndexOperations indexOperations;

    @InjectMocks
    private ElasticsearchProductIndexer indexer;

    private final Product product = new Product("1", "Backpack", "A bag", 99.0, "img", new Category(null, "bags"));

    @Test
    void indexSavesADocumentBuiltFromTheProduct() {
        when(operations.indexOps(ProductDocument.class)).thenReturn(indexOperations);
        when(indexOperations.exists()).thenReturn(true);

        indexer.index(product);

        ArgumentCaptor<ProductDocument> captor = ArgumentCaptor.forClass(ProductDocument.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("1");
        assertThat(captor.getValue().getCategory()).isEqualTo("bags");
        assertThat(captor.getValue().getPrice()).isEqualTo(99.0);
    }

    @Test
    void indexIsCreatedOnlyWhenMissingAndOnlyOnce() {
        when(operations.indexOps(ProductDocument.class)).thenReturn(indexOperations);
        when(indexOperations.exists()).thenReturn(false);

        indexer.index(product);
        indexer.index(product);

        verify(indexOperations, times(1)).createWithMapping();
    }

    @Test
    void elasticsearchBeingDownNeverBreaksTheCaller() {
        when(operations.indexOps(ProductDocument.class)).thenReturn(indexOperations);
        when(indexOperations.exists()).thenThrow(new RuntimeException("connection refused"));

        assertThatCode(() -> indexer.index(product)).doesNotThrowAnyException();
        verify(repository, never()).save(any());
    }

    @Test
    void removeDeletesById() {
        indexer.remove("1");

        verify(repository).deleteById("1");
    }

    @Test
    void removeSwallowsFailures() {
        org.mockito.Mockito.doThrow(new RuntimeException("down")).when(repository).deleteById("1");

        assertThatCode(() -> indexer.remove("1")).doesNotThrowAnyException();
    }
}
