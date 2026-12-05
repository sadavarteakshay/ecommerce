package com.ecommerce.order.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.order.clients.ProductCatalog;
import com.ecommerce.order.clients.ProductInfo;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private ProductCatalog catalog;

    private RequestPostProcessor user(String id) {
        return jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private void productExists() {
        org.mockito.Mockito.when(catalog.findById("p1"))
                .thenReturn(Optional.of(new ProductInfo("p1", "Backpack", new BigDecimal("19.99"))));
        org.mockito.Mockito.when(catalog.findById("missing")).thenReturn(Optional.empty());
    }

    private void add(String user, String body) throws Exception {
        mockMvc.perform(post("/cart/items").with(user(user)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void emptyCartHasZeroTotal() throws Exception {
        mockMvc.perform(get("/cart").with(user("u1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0.0));
    }

    @Test
    void addingSameProductTwiceAddsQuantities() throws Exception {
        productExists();
        add("u1", "{\"productId\":\"p1\",\"quantity\":2}");
        mockMvc.perform(post("/cart/items").with(user("u1")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"p1\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.total").value(59.97));
    }

    @Test
    void unknownProductIs404() throws Exception {
        productExists();
        mockMvc.perform(post("/cart/items").with(user("u1")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"missing\",\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidQuantityIs400() throws Exception {
        mockMvc.perform(post("/cart/items").with(user("u1")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"p1\",\"quantity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cartsAreSeparatePerUser() throws Exception {
        productExists();
        add("u1", "{\"productId\":\"p1\",\"quantity\":1}");
        mockMvc.perform(get("/cart").with(user("u2")))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void removeAndClearEmptyTheCart() throws Exception {
        productExists();
        add("u1", "{\"productId\":\"p1\",\"quantity\":1}");
        mockMvc.perform(delete("/cart/items/p1").with(user("u1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
        add("u1", "{\"productId\":\"p1\",\"quantity\":1}");
        mockMvc.perform(delete("/cart").with(user("u1"))).andExpect(status().isNoContent());
        mockMvc.perform(get("/cart").with(user("u1"))).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void anonymousIs401() throws Exception {
        mockMvc.perform(get("/cart")).andExpect(status().isUnauthorized());
    }

    @Test
    void serviceTokenWithoutUserRoleIsForbidden() throws Exception {
        mockMvc.perform(get("/cart").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE"))))
                .andExpect(status().isForbidden());
    }
}
