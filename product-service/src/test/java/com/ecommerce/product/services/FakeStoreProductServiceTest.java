package com.ecommerce.product.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.product.dtos.FakeStoreProductDto;
import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Product;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class FakeStoreProductServiceTest {

    private static final String BASE = "http://fake";

    @Mock
    private RestTemplate restTemplate;

    private FakeStoreProductService service;

    @BeforeEach
    void setUp() {
        service = new FakeStoreProductService(restTemplate, BASE);
    }

    private FakeStoreProductDto dto(String id, String title, String category) {
        FakeStoreProductDto d = new FakeStoreProductDto();
        d.setId(id);
        d.setTitle(title);
        d.setCategory(category);
        d.setPrice(9.5);
        return d;
    }

    @Test
    void getAllConvertsDtos() {
        when(restTemplate.getForObject(BASE + "/products", FakeStoreProductDto[].class))
                .thenReturn(new FakeStoreProductDto[] {dto("1", "A", "bags"), dto("2", "B", "rings")});

        List<Product> products = service.getAllProducts();

        assertThat(products).extracting(Product::getTitle).containsExactly("A", "B");
        assertThat(products.get(1).getCategory().getName()).isEqualTo("rings");
    }

    @Test
    void getAllHandlesNullBody() {
        when(restTemplate.getForObject(BASE + "/products", FakeStoreProductDto[].class)).thenReturn(null);

        assertThat(service.getAllProducts()).isEmpty();
    }

    @Test
    void getByIdIsEmptyWhenUpstreamReturnsNull() {
        when(restTemplate.getForObject(BASE + "/products/9", FakeStoreProductDto.class)).thenReturn(null);

        assertThat(service.getProductById("9")).isEmpty();
    }

    @Test
    void patchMergesWithExistingProduct() {
        when(restTemplate.getForObject(BASE + "/products/1", FakeStoreProductDto.class))
                .thenReturn(dto("1", "Old title", "bags"));

        Optional<Product> updated = service.updateProduct("1", new ProductRequestDto(null, null, 20.0, null, null));

        assertThat(updated).isPresent();
        assertThat(updated.get().getTitle()).isEqualTo("Old title");
        assertThat(updated.get().getPrice()).isEqualTo(20.0);
        verify(restTemplate).put(eq(BASE + "/products/1"), any(FakeStoreProductDto.class));
    }

    @Test
    void deleteOfUnknownProductSkipsUpstreamDelete() {
        when(restTemplate.getForObject(BASE + "/products/5", FakeStoreProductDto.class)).thenReturn(null);

        assertThat(service.deleteProduct("5")).isFalse();
        verify(restTemplate, never()).delete(any(String.class));
    }

    @Test
    void categoriesComeFromUpstreamList() {
        when(restTemplate.getForObject(BASE + "/products/categories", String[].class))
                .thenReturn(new String[] {"bags", "rings"});

        assertThat(service.getAllCategories()).containsExactly("bags", "rings");
    }
}
