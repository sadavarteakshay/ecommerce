package com.ecommerce.product.controllers;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.product.config.SecurityConfig;
import com.ecommerce.product.models.Product;
import com.ecommerce.product.services.ProductService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductSecurityTest {

    private static final String BODY = "{\"title\":\"Cap\",\"price\":3,\"category\":\"hats\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void readingProductsNeedsNoToken() throws Exception {
        when(productService.getProducts(org.mockito.ArgumentMatchers.any()))
                .thenReturn(org.springframework.data.domain.Page.empty());

        mockMvc.perform(get("/products")).andExpect(status().isOk());
    }

    @Test
    void writingWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void writingAsPlainUserReturns403() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingAsPlainUserReturns403() throws Exception {
        mockMvc.perform(delete("/products/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreate() throws Exception {
        when(productService.createProduct(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new Product("1", "Cap", null, 3, null, null));

        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isCreated());
    }

    @Test
    void serviceClientCanCreate() throws Exception {
        when(productService.createProduct(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new Product("1", "Cap", null, 3, null, null));

        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(BODY)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE"))))
                .andExpect(status().isCreated());
    }

    @Test
    void rolesClaimIsMappedToAuthorities() throws Exception {
        var converter = new SecurityConfig().jwtAuthenticationConverter();
        var token = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("t").header("alg", "none")
                .claim("roles", List.of("ADMIN")).build();

        org.assertj.core.api.Assertions.assertThat(converter.convert(token).getAuthorities())
                .extracting(Object::toString).containsExactly("ROLE_ADMIN");
    }
}
