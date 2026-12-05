package com.ecommerce.payment.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.repositories.PaymentRepository;
import com.ecommerce.payment.services.PaymentService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class PaymentSucceededEventTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ApplicationEvents events;

    @MockBean
    private JwtDecoder jwtDecoder;

    private void pending(String ref) {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId("o1");
        p.setUserId("u1");
        p.setAmount(new BigDecimal("59.97"));
        p.setProviderReference(ref);
        paymentRepository.saveAndFlush(p);
    }

    @Test
    void successfulPaymentPublishesPaymentSucceeded() {
        pending("cs_1");
        paymentService.updateStatus("cs_1", PaymentStatus.SUCCEEDED);

        DomainEvent event = events.stream(DomainEvent.class).findFirst().orElseThrow();
        assertThat(event.topic()).isEqualTo("payment.succeeded");
        PaymentSucceeded payload = (PaymentSucceeded) event.payload();
        assertThat(payload.orderId()).isEqualTo("o1");
        assertThat(payload.userId()).isEqualTo("u1");
        assertThat(payload.amount()).isEqualByComparingTo("59.97");
    }

    @Test
    void expiredPaymentPublishesNothingToKafka() {
        pending("cs_2");
        paymentService.updateStatus("cs_2", PaymentStatus.EXPIRED);
        assertThat(events.stream(DomainEvent.class)).isEmpty();
    }
}
