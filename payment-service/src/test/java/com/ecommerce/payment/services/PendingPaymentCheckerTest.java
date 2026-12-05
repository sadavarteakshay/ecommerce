package com.ecommerce.payment.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "payments.pending-check.min-age-minutes=0")
@ActiveProfiles("test")
@Transactional
class PendingPaymentCheckerTest {

    @Autowired
    private PendingPaymentChecker checker;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockBean
    private PaymentGateway gateway;

    @MockBean
    private JwtDecoder jwtDecoder;

    private void pending(String orderId, String ref) {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId(orderId);
        p.setUserId("u1");
        p.setAmount(new BigDecimal("10.00"));
        p.setProviderReference(ref);
        paymentRepository.save(p);
    }

    private PaymentStatus statusOf(String orderId) {
        paymentRepository.flush();
        return paymentRepository.findByOrderId(orderId).orElseThrow().getStatus();
    }

    @Test
    void paidAndExpiredCheckoutsAreSettledAndOpenOnesAreLeftAlone() throws Exception {
        pending("paid", "cs_paid");
        pending("expired", "cs_expired");
        pending("open", "cs_open");
        when(gateway.fetchOutcome("cs_paid")).thenReturn(CheckoutOutcome.PAID);
        when(gateway.fetchOutcome("cs_expired")).thenReturn(CheckoutOutcome.EXPIRED);
        when(gateway.fetchOutcome("cs_open")).thenReturn(CheckoutOutcome.STILL_OPEN);
        Thread.sleep(5); // createdAt must be strictly before "now"

        assertThat(checker.checkPendingPayments()).isEqualTo(2);
        assertThat(statusOf("paid")).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(statusOf("expired")).isEqualTo(PaymentStatus.EXPIRED);
        assertThat(statusOf("open")).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void oneFailingLookupDoesNotStopTheOthers() throws Exception {
        pending("broken", "cs_broken");
        pending("paid", "cs_paid");
        when(gateway.fetchOutcome("cs_broken")).thenThrow(new RuntimeException("stripe down"));
        when(gateway.fetchOutcome("cs_paid")).thenReturn(CheckoutOutcome.PAID);
        Thread.sleep(5);

        assertThat(checker.checkPendingPayments()).isEqualTo(1);
        assertThat(statusOf("broken")).isEqualTo(PaymentStatus.PENDING);
        assertThat(statusOf("paid")).isEqualTo(PaymentStatus.SUCCEEDED);
    }
}
