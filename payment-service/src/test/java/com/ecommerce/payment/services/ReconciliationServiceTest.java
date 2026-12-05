package com.ecommerce.payment.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.entities.ReconciliationReport;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "payments.reconciliation.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReconciliationServiceTest {

    @Autowired
    private ReconciliationService service;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentGateway gateway;

    @MockBean
    private JwtDecoder jwtDecoder;

    private void payment(String order, PaymentStatus status, CheckoutOutcome stripe) {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId(order);
        p.setUserId("u1");
        p.setAmount(new BigDecimal("10.00"));
        p.setStatus(status);
        p.setProviderReference("cs_" + order);
        paymentRepository.saveAndFlush(p);
        when(gateway.fetchOutcome("cs_" + order)).thenReturn(stripe);
    }

    private PaymentStatus statusOf(String order) {
        paymentRepository.flush();
        return paymentRepository.findByOrderId(order).orElseThrow().getStatus();
    }

    @Test
    void settledPendingPaymentIsFixedAndMatchingOnesAreLeftAlone() {
        payment("lost-webhook", PaymentStatus.PENDING, CheckoutOutcome.PAID);
        payment("fine-paid", PaymentStatus.SUCCEEDED, CheckoutOutcome.PAID);
        payment("still-open", PaymentStatus.PENDING, CheckoutOutcome.STILL_OPEN);

        ReconciliationReport report = service.reconcile();

        assertThat(report.getChecked()).isEqualTo(3);
        assertThat(report.getFixed()).isEqualTo(1);
        assertThat(report.getMismatches()).isZero();
        assertThat(statusOf("lost-webhook")).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(statusOf("still-open")).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void disagreementsAreReportedButNeverChangedAutomatically() {
        payment("paid-but-we-say-failed", PaymentStatus.FAILED, CheckoutOutcome.PAID);
        payment("we-say-paid-stripe-open", PaymentStatus.SUCCEEDED, CheckoutOutcome.STILL_OPEN);

        ReconciliationReport report = service.reconcile();

        assertThat(report.getMismatches()).isEqualTo(2);
        assertThat(report.getDetails()).contains("paid-but-we-say-failed").contains("we-say-paid-stripe-open");
        assertThat(statusOf("paid-but-we-say-failed")).isEqualTo(PaymentStatus.FAILED);
        assertThat(statusOf("we-say-paid-stripe-open")).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void stripeErrorsAreCountedAndDoNotStopTheRun() {
        payment("broken", PaymentStatus.PENDING, CheckoutOutcome.STILL_OPEN);
        when(gateway.fetchOutcome("cs_broken")).thenThrow(new RuntimeException("timeout"));
        payment("ok", PaymentStatus.PENDING, CheckoutOutcome.EXPIRED);

        ReconciliationReport report = service.reconcile();

        assertThat(report.getErrors()).isEqualTo(1);
        assertThat(report.getFixed()).isEqualTo(1);
        assertThat(statusOf("ok")).isEqualTo(PaymentStatus.EXPIRED);
    }

    @Test
    void consistencyRules() {
        assertThat(ReconciliationService.consistent(PaymentStatus.FAILED, CheckoutOutcome.EXPIRED)).isTrue();
        assertThat(ReconciliationService.consistent(PaymentStatus.EXPIRED, CheckoutOutcome.PAID)).isFalse();
    }

    @Test
    void onlyAdminsCanRunAndReadReports() throws Exception {
        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        mockMvc.perform(post("/reconciliation/run").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/reconciliation/run").with(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.checked").value(0));
        mockMvc.perform(get("/reconciliation/reports").with(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
