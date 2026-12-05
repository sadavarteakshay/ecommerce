package com.ecommerce.product.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.product.config.SecurityConfig;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.search.ProductReindexService;
import com.ecommerce.product.search.ProductSearchCriteria;
import com.ecommerce.product.search.ProductSearchService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductSearchController.class)
@Import(SecurityConfig.class)
class ProductSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductSearchService searchService;

    @MockBean
    private ProductReindexService reindexService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void searchIsPublicAndPassesFiltersToTheService() throws Exception {
        Product product = new Product("1", "Backpack", "d", 99.0, "i", new Category(null, "bags"));
        when(searchService.search(any(), any())).thenReturn(new PageImpl<>(List.of(product), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/products/search?q=back&category=bags&minPrice=10&maxPrice=200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Backpack"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(searchService).search(eq(new ProductSearchCriteria("back", "bags", 10.0, 200.0)), any());
    }

    @Test
    void invertedPriceRangeReturns400() throws Exception {
        mockMvc.perform(get("/products/search?minPrice=200&maxPrice=10")).andExpect(status().isBadRequest());
    }

    @Test
    void badSortFieldReturns400() throws Exception {
        mockMvc.perform(get("/products/search?sort=secret")).andExpect(status().isBadRequest());
    }

    @Test
    void nonNumericPriceReturns400() throws Exception {
        mockMvc.perform(get("/products/search?minPrice=abc")).andExpect(status().isBadRequest());
    }

    @Test
    void reindexNeedsAnAdmin() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/products/search/reindex"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/products/search/reindex")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void reindexReturnsHowManyWereProcessed() throws Exception {
        when(reindexService.reindexAll()).thenReturn(42);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/products/search/reindex")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(42));
    }
}
