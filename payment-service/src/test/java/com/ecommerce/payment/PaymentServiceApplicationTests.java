package com.ecommerce.payment;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.repositories.PaymentRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PaymentServiceApplicationTests {

    @Autowired
    private PaymentRepository paymentRepository;

    @MockBean
    private JwtDecoder jwtDecoder;

    private PaymentEntity payment(String orderId, String ref) {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId(orderId);
        p.setUserId("user-1");
        p.setAmount(new BigDecimal("59.97"));
        p.setProviderReference(ref);
        return p;
    }

    @Test
    void paymentIsSavedAndFoundByOrderAndProviderReference() {
        paymentRepository.saveAndFlush(payment("order-1", "cs_test_1"));

        PaymentEntity byOrder = paymentRepository.findByOrderId("order-1").orElseThrow();
        assertThat(byOrder.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(byOrder.getAmount()).isEqualByComparingTo("59.97");
        assertThat(paymentRepository.findByProviderReference("cs_test_1")).isPresent();
    }

    @Test
    void pendingPaymentsCanBeListed() {
        PaymentEntity done = payment("order-2", "cs_test_2");
        done.setStatus(PaymentStatus.SUCCEEDED);
        paymentRepository.save(done);
        paymentRepository.saveAndFlush(payment("order-3", "cs_test_3"));

        assertThat(paymentRepository.findByStatus(PaymentStatus.PENDING))
                .extracting(PaymentEntity::getOrderId).containsExactly("order-3");
    }
}
