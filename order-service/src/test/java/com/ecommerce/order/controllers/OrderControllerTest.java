package com.ecommerce.order.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.order.clients.PaymentClient;
import com.ecommerce.order.clients.PaymentInfo;
import com.ecommerce.order.clients.ProductCatalog;
import com.ecommerce.order.exceptions.UpstreamException;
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

    @MockBean
    private PaymentClient paymentClient;

    @org.junit.jupiter.api.BeforeEach
    void defaultPaymentLink() {
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(new PaymentInfo("PENDING", "https://pay.example/default"));
    }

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
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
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

    private String placeOrder(String user) throws Exception {
        addToCart(user, 1);
        String body = mockMvc.perform(post("/orders").with(user(user))).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.id");
    }

    @Test
    void orderGetsPaymentLinkAndWaitsForPayment() throws Exception {
        productExists();
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("u1"), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(new PaymentInfo("PENDING", "https://pay.example/1"));
        addToCart("u1", 1);
        mockMvc.perform(post("/orders").with(user("u1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.paymentUrl").value("https://pay.example/1"));
    }

    @Test
    void orderSurvivesPaymentServiceBeingDownAndCanBePaidLater() throws Exception {
        productExists();
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenThrow(new UpstreamException("down", null));
        String id = placeOrder("u1");
        mockMvc.perform(get("/orders/" + id).with(user("u1"))).andExpect(jsonPath("$.status").value("CREATED"));

        org.mockito.Mockito.reset(paymentClient);
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(new PaymentInfo("PENDING", "https://pay.example/2"));
        mockMvc.perform(post("/orders/" + id + "/pay").with(user("u1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void readingAPendingOrderPicksUpAMissedPayment() throws Exception {
        productExists();
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(new PaymentInfo("PENDING", "https://pay.example/3"));
        String id = placeOrder("u1");
        org.mockito.Mockito.when(paymentClient.findByOrderId(id))
                .thenReturn(Optional.of(new PaymentInfo("SUCCEEDED", "https://pay.example/3")));
        mockMvc.perform(get("/orders/" + id).with(user("u1"))).andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void paymentServiceCanReportResultButCustomersCannot() throws Exception {
        productExists();
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(new PaymentInfo("PENDING", "https://pay.example/4"));
        String id = placeOrder("u1");
        String body = "{\"status\":\"SUCCEEDED\"}";
        mockMvc.perform(put("/internal/orders/" + id + "/payment-status").with(user("u1"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        RequestPostProcessor service = jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE"));
        mockMvc.perform(put("/internal/orders/" + id + "/payment-status").with(service)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        // a late "expired" message must not undo a paid order
        mockMvc.perform(put("/internal/orders/" + id + "/payment-status").with(service)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"EXPIRED\"}"))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void paidOrderCannotBePaidAgain() throws Exception {
        productExists();
        org.mockito.Mockito.when(paymentClient.createPayment(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(new PaymentInfo("PENDING", "https://pay.example/5"));
        String id = placeOrder("u1");
        mockMvc.perform(put("/internal/orders/" + id + "/payment-status")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SUCCEEDED\"}"));
        mockMvc.perform(post("/orders/" + id + "/pay").with(user("u1"))).andExpect(status().isBadRequest());
    }
}
