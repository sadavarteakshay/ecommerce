package com.ecommerce.payment.controllers;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.payment.gateway.CheckoutSession;
import com.ecommerce.payment.gateway.PaymentGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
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
class PaymentControllerTest {

    private static final String BODY = "{\"orderId\":\"o1\",\"userId\":\"u1\",\"amount\":59.97,\"currency\":\"USD\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private PaymentGateway gateway;

    private RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @BeforeEach
    void stubGateway() {
        when(gateway.createCheckout(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                ArgumentMatchers.any())).thenReturn(new CheckoutSession("cs_test_1", "https://pay.example/cs_test_1"));
    }

    private org.springframework.test.web.servlet.ResultActions create(String role) throws Exception {
        return mockMvc.perform(post("/payments").with(role(role)).contentType(MediaType.APPLICATION_JSON).content(BODY));
    }

    @Test
    void serviceCanCreatePaymentLink() throws Exception {
        create("SERVICE").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentUrl").value("https://pay.example/cs_test_1"))
                .andExpect(jsonPath("$.amount").value(59.97));
    }

    @Test
    void askingTwiceForSameOrderDoesNotCallStripeAgain() throws Exception {
        create("SERVICE").andExpect(status().isCreated());
        create("SERVICE").andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentUrl").value("https://pay.example/cs_test_1"));
        verify(gateway, times(1)).createCheckout(ArgumentMatchers.any(), ArgumentMatchers.any(),
                ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void customersCannotCallThePaymentApi() throws Exception {
        create("USER").andExpect(status().isForbidden());
        verify(gateway, never()).createCheckout(ArgumentMatchers.any(), ArgumentMatchers.any(),
                ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void tinyAmountIsRejected() throws Exception {
        mockMvc.perform(post("/payments").with(role("SERVICE")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":\"o1\",\"userId\":\"u1\",\"amount\":0.10}")).andExpect(status().isBadRequest());
    }

    @Test
    void paymentCanBeReadByOrderAndMissingIs404() throws Exception {
        create("SERVICE");
        mockMvc.perform(get("/payments/order/o1").with(role("SERVICE"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("o1"));
        mockMvc.perform(get("/payments/order/nope").with(role("SERVICE"))).andExpect(status().isNotFound());
    }
}
