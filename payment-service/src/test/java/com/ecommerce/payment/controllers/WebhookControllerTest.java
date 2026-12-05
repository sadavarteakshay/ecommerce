package com.ecommerce.payment.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.repositories.PaymentRepository;
import com.stripe.net.Webhook;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "stripe.webhook-secret=whsec_test")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private com.ecommerce.payment.repositories.ProcessedWebhookEventRepository processedEvents;

    @MockBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void pendingPayment() {
        PaymentEntity p = new PaymentEntity();
        p.setOrderId("o1");
        p.setUserId("u1");
        p.setAmount(new BigDecimal("59.97"));
        p.setProviderReference("cs_test_1");
        paymentRepository.saveAndFlush(p);
    }

    private String event(String type) {
        return event("evt_" + type, type);
    }

    private String event(String id, String type) {
        return "{\"id\":\"" + id + "\",\"object\":\"event\",\"api_version\":\"2024-06-20\",\"created\":1,"
                + "\"livemode\":false,\"type\":\"" + type + "\",\"data\":{\"object\":{\"id\":\"cs_test_1\","
                + "\"object\":\"checkout.session\"}}}";
    }

    /** Builds the header Stripe would send: t=<time>,v1=HMAC-SHA256(secret, "<time>.<payload>"). */
    private String sign(String payload, String secret) throws Exception {
        long t = System.currentTimeMillis() / 1000;
        return "t=" + t + ",v1=" + Webhook.Util.computeHmacSha256(secret, t + "." + payload);
    }

    private ResultActions send(String payload, String signature) throws Exception {
        var req = post("/webhooks/stripe").contentType(MediaType.APPLICATION_JSON).content(payload);
        if (signature != null) {
            req = req.header("Stripe-Signature", signature);
        }
        return mockMvc.perform(req);
    }

    private PaymentStatus currentStatus() {
        paymentRepository.flush();
        return paymentRepository.findByOrderId("o1").orElseThrow().getStatus();
    }

    @Test
    void signedCompletedEventMarksPaymentSucceeded() throws Exception {
        String body = event("checkout.session.completed");
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void expiredEventMarksPaymentExpired() throws Exception {
        String body = event("checkout.session.expired");
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.EXPIRED);
    }

    @Test
    void wrongSignatureIsRejectedAndPaymentUntouched() throws Exception {
        String body = event("checkout.session.completed");
        send(body, sign(body, "whsec_other")).andExpect(status().isBadRequest());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void missingSignatureIsRejected() throws Exception {
        send(event("checkout.session.completed"), null).andExpect(status().isBadRequest());
    }

    @Test
    void repeatedDeliveryDoesNotChangeAFinalPayment() throws Exception {
        String done = event("checkout.session.completed");
        send(done, sign(done, "whsec_test")).andExpect(status().isOk());
        String late = event("checkout.session.expired");
        send(late, sign(late, "whsec_test")).andExpect(status().isOk());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void unrelatedEventsAreAcknowledgedAndIgnored() throws Exception {
        String body = event("customer.created");
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(currentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void sameEventIdDeliveredTwiceIsRecordedOnceAndNotReprocessed() throws Exception {
        String body = event("evt_same", "checkout.session.completed");
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(processedEvents.count()).isEqualTo(1);
        assertThat(currentStatus()).isEqualTo(PaymentStatus.SUCCEEDED);

        // Simulate the payment being reset (e.g. an operator fix); a replay of the same event must not undo it.
        PaymentEntity p = paymentRepository.findByOrderId("o1").orElseThrow();
        p.setStatus(PaymentStatus.PENDING);
        paymentRepository.saveAndFlush(p);
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(processedEvents.count()).isEqualTo(1);
        assertThat(currentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void ignoredEventTypesAreNotRecorded() throws Exception {
        String body = event("customer.created");
        send(body, sign(body, "whsec_test")).andExpect(status().isOk());
        assertThat(processedEvents.count()).isZero();
    }
}
