package com.ecommerce.order.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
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
class OrderControllerTest {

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


    private void addToCart(String user, int qty) throws Exception {
        mockMvc.perform(post("/cart/items").with(user(user)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"p1\",\"quantity\":" + qty + "}")).andExpect(status().isOk());
    }

    @Test
    void emptyCartCannotBeOrdered() throws Exception {
        mockMvc.perform(post("/orders").with(user("u1"))).andExpect(status().isBadRequest());
    }

    @Test
    void placingOrderSnapshotsPricesAndEmptiesCart() throws Exception {
        productExists();
        addToCart("u1", 3);
        mockMvc.perform(post("/orders").with(user("u1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalAmount").value(59.97))
                .andExpect(jsonPath("$.items[0].title").value("Backpack"))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
        mockMvc.perform(get("/cart").with(user("u1"))).andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(get("/orders").with(user("u1"))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void orderOfAnotherUserIsNotFound() throws Exception {
        productExists();
        addToCart("u1", 1);
        String body = mockMvc.perform(post("/orders").with(user("u1"))).andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(body, "$.id");
        mockMvc.perform(get("/orders/" + id).with(user("u1"))).andExpect(status().isOk());
        mockMvc.perform(get("/orders/" + id).with(user("u2"))).andExpect(status().isNotFound());
    }

    @Test
    void productRemovedSinceAddingBlocksOrder() throws Exception {
        productExists();
        addToCart("u1", 1);
        org.mockito.Mockito.when(catalog.findById("p1")).thenReturn(Optional.empty());
        mockMvc.perform(post("/orders").with(user("u1"))).andExpect(status().isBadRequest());
    }
}
