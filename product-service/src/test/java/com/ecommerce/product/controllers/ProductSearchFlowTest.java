package com.ecommerce.product.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.services.ProductService;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Whole stack (security, controller, service, H2) for paging, sorting and search. Elasticsearch is off. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductSearchFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductService productService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void seed() {
        IntStream.rangeClosed(1, 7).forEach(i -> productService.createProduct(
                new ProductRequestDto("Item " + i, i % 2 == 0 ? "even gadget" : "odd widget", i * 10.0, "img",
                        i % 2 == 0 ? "even" : "odd")));
    }

    @Test
    void secondPageOfThreeHasTheRightSliceAndTotals() throws Exception {
        mockMvc.perform(get("/products?page=1&size=3&sort=price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].title").value("Item 4"))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void lastPageIsShort() throws Exception {
        mockMvc.perform(get("/products?page=2&size=3&sort=price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Item 1"));
    }

    @Test
    void pageBeyondTheEndIsEmptyNotAnError() throws Exception {
        mockMvc.perform(get("/products?page=50&size=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(7));
    }

    @Test
    void searchCombinesTextCategoryAndPriceWithPaging() throws Exception {
        mockMvc.perform(get("/products/search?q=gadget&category=even&minPrice=30&sort=price,desc&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Item 6"))
                .andExpect(jsonPath("$.content[1].title").value("Item 4"));
    }

    @Test
    void searchWithNoMatchReturnsAnEmptyPage() throws Exception {
        mockMvc.perform(get("/products/search?q=nothing-like-this"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void invalidSortIsA400OnBothEndpoints() throws Exception {
        mockMvc.perform(get("/products?sort=deleted")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/products/search?sort=deleted")).andExpect(status().isBadRequest());
    }

    @Test
    void reindexWithElasticsearchOffStillAnswersForAdmins() throws Exception {
        mockMvc.perform(post("/products/search/reindex").contentType(MediaType.APPLICATION_JSON)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(7));
    }
}
