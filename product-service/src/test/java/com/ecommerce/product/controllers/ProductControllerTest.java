package com.ecommerce.product.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.product.config.SecurityConfig;
import com.ecommerce.product.dtos.ProductRequestDto;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.services.ProductService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private Product sample(String id) {
        return new Product(id, "Backpack", "A bag", 109.95, "img.png", new Category(null, "bags"));
    }

    @Test
    void getAllProductsReturns200WithList() throws Exception {
        when(productService.getProducts(any()))
                .thenReturn(new PageImpl<>(List.of(sample("1"), sample("2")), PageRequest.of(0, 20), 2));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Backpack"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void getProductByIdReturns200() throws Exception {
        when(productService.getProductById("1")).thenReturn(Optional.of(sample("1")));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.category").value("bags"));
    }

    @Test
    void getUnknownProductReturns404() throws Exception {
        when(productService.getProductById("99")).thenReturn(Optional.empty());

        mockMvc.perform(get("/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product with id 99 not found"));
    }

    @Test
    void createProductReturns201WithLocation() throws Exception {
        when(productService.createProduct(any())).thenReturn(sample("21"));

        mockMvc.perform(post("/products").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Backpack\",\"price\":109.95,\"category\":\"bags\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/products/21"));
    }

    @Test
    void deleteProductReturns204() throws Exception {
        when(productService.deleteProduct(eq("1"))).thenReturn(true);

        mockMvc.perform(delete("/products/1").with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void deleteUnknownProductReturns404() throws Exception {
        when(productService.deleteProduct(eq("99"))).thenReturn(false);

        mockMvc.perform(delete("/products/99").with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void malformedBodyReturns400() throws Exception {
        mockMvc.perform(post("/products").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void unexpectedErrorReturns500() throws Exception {
        when(productService.getProducts(any())).thenThrow(new IllegalStateException("boom"));

        mockMvc.perform(get("/products")).andExpect(status().isInternalServerError());
    }

    @Test
    void categoriesReturnsList() throws Exception {
        when(productService.getAllCategories()).thenReturn(List.of("bags", "jewelery"));

        mockMvc.perform(get("/products/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1]").value("jewelery"));
    }

    @Test
    void putReplacesProductAndReturns200() throws Exception {
        when(productService.replaceProduct(eq("1"), any())).thenReturn(Optional.of(sample("1")));

        mockMvc.perform(put("/products/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Backpack\",\"price\":109.95,\"category\":\"bags\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Backpack"));
    }

    @Test
    void putUnknownProductReturns404() throws Exception {
        when(productService.replaceProduct(eq("99"), any())).thenReturn(Optional.empty());

        mockMvc.perform(put("/products/99").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchPassesOnlyGivenFieldsToService() throws Exception {
        when(productService.updateProduct(eq("1"), any())).thenReturn(Optional.of(sample("1")));

        mockMvc.perform(patch("/products/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":5.5}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ProductRequestDto> captor = ArgumentCaptor.forClass(ProductRequestDto.class);
        Mockito.verify(productService).updateProduct(eq("1"), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getPrice()).isEqualTo(5.5);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getTitle()).isNull();
    }

    @Test
    void patchUnknownProductReturns404() throws Exception {
        when(productService.updateProduct(eq("99"), any())).thenReturn(Optional.empty());

        mockMvc.perform(patch("/products/99").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createBodyIsPassedToService() throws Exception {
        when(productService.createProduct(any())).thenReturn(sample("7"));

        mockMvc.perform(post("/products").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Cap\",\"price\":3,\"category\":\"hats\"}"))
                .andExpect(status().isCreated());

        ArgumentCaptor<ProductRequestDto> captor = ArgumentCaptor.forClass(ProductRequestDto.class);
        Mockito.verify(productService).createProduct(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getCategory()).isEqualTo("hats");
    }

    @Test
    void wrongContentTypeReturns415() throws Exception {
        mockMvc.perform(post("/products").with(admin()).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(delete("/products").with(admin())).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void pagingAndSortParamsReachTheService() throws Exception {
        when(productService.getProducts(any()))
                .thenReturn(new PageImpl<>(List.of(sample("1")), PageRequest.of(2, 5), 11));

        mockMvc.perform(get("/products?page=2&size=5&sort=price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));

        ArgumentCaptor<org.springframework.data.domain.Pageable> captor =
                ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        Mockito.verify(productService).getProducts(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getSort().getOrderFor("price").isDescending())
                .isTrue();
    }

    @Test
    void unknownSortFieldReturns400() throws Exception {
        mockMvc.perform(get("/products?sort=password,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Cannot sort by")));
    }

    @Test
    void oversizedPageReturns400() throws Exception {
        mockMvc.perform(get("/products?size=1000")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/products?page=-1")).andExpect(status().isBadRequest());
    }
}
