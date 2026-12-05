package com.ecommerce.payment.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {"storefront.success-url=http://shop.test/ok", "storefront.cancel-url=http://shop.test/no"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CallbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockBean
    private PaymentGateway gateway;

    @MockBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void pending() {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId("o1");
        p.setUserId("u1");
        p.setAmount(new BigDecimal("10.00"));
        p.setProviderReference("cs_1");
        paymentRepository.saveAndFlush(p);
    }

    private PaymentStatus currentStatus() {
        paymentRepository.flush();
        return paymentRepository.findByOrderId("o1").orElseThrow().getStatus();
    }

    @Test
    void successReturnAsksStripeThenRedirectsWithTheOrderId() throws Exception {
        when(gateway.fetchOutcome("cs_1")).thenReturn(CheckoutOutcome.PAID);
        mockMvc.perform(get("/payments/callback/success").param("session_id", "cs_1"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://shop.test/ok?orderId=o1"));
        assertThat(currentStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void openingTheUrlWithoutPayingDoesNotMarkItPaid() throws Exception {
        when(gateway.fetchOutcome("cs_1")).thenReturn(CheckoutOutcome.STILL_OPEN);
        mockMvc.perform(get("/payments/callback/success").param("session_id", "cs_1")).andExpect(status().isFound());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void unknownSessionStillRedirectsAndNeverCallsStripe() throws Exception {
        mockMvc.perform(get("/payments/callback/success").param("session_id", "cs_other"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://shop.test/ok"));
        verify(gateway, never()).fetchOutcome("cs_other");
    }

    @Test
    void stripeBeingDownDoesNotBreakTheRedirect() throws Exception {
        when(gateway.fetchOutcome("cs_1")).thenThrow(new RuntimeException("stripe down"));
        mockMvc.perform(get("/payments/callback/success").param("session_id", "cs_1"))
                .andExpect(status().isFound());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void cancelRedirectsToTheStorefront() throws Exception {
        mockMvc.perform(get("/payments/callback/cancel"))
                .andExpect(status().isFound()).andExpect(header().string("Location", "http://shop.test/no"));
    }
}
