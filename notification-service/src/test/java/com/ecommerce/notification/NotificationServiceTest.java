package com.ecommerce.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.notification.entities.NotificationLog;
import com.ecommerce.notification.entities.NotificationStatus;
import com.ecommerce.notification.entities.NotificationType;
import com.ecommerce.notification.events.OrderPlaced;
import com.ecommerce.notification.events.PaymentSucceeded;
import com.ecommerce.notification.events.UserSignedUp;
import com.ecommerce.notification.listeners.EventListeners;
import com.ecommerce.notification.mail.EmailSender;
import com.ecommerce.notification.repositories.NotificationLogRepository;
import com.ecommerce.notification.services.NotificationService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceTest {

    /** Records emails instead of using SMTP; can be told to fail. */
    static class FakeEmailSender implements EmailSender {
        record Mail(String to, String subject, String body) { }

        final List<Mail> sent = new ArrayList<>();
        boolean failing;

        @Override
        public void send(String to, String subject, String body) {
            if (failing) {
                throw new IllegalStateException("smtp down");
            }
            sent.add(new Mail(to, subject, body));
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        FakeEmailSender fakeEmailSender() {
            return new FakeEmailSender();
        }
    }

    @Autowired
    private NotificationService service;

    @Autowired
    private EventListeners listeners;

    @Autowired
    private FakeEmailSender mail;

    @Autowired
    private NotificationLogRepository logs;

    @BeforeEach
    void reset() {
        mail.sent.clear();
        mail.failing = false;
    }

    private void signUp() {
        service.onUserSignedUp(new UserSignedUp("u1", "asha@example.com", "Asha"));
    }

    @Test
    void signupSendsWelcomeEmail() {
        signUp();
        assertThat(mail.sent).hasSize(1);
        assertThat(mail.sent.get(0).to()).isEqualTo("asha@example.com");
        assertThat(mail.sent.get(0).body()).contains("Asha");
    }

    @Test
    void orderAndPaymentEmailsGoToTheAddressSeenAtSignup() {
        signUp();
        service.onOrderPlaced(new OrderPlaced("order-12345678", "u1", new BigDecimal("59.97"), "USD", 2));
        service.onPaymentSucceeded(new PaymentSucceeded("order-12345678", "u1", new BigDecimal("59.97"), "USD"));
        assertThat(mail.sent).hasSize(3);
        assertThat(mail.sent.get(1).subject()).contains("order-12");
        assertThat(mail.sent.get(2).body()).contains("59.97 USD");
    }

    @Test
    void redeliveredEventDoesNotSendTwice() {
        signUp();
        signUp();
        assertThat(mail.sent).hasSize(1);
    }

    @Test
    void unknownUserIsSkippedAndRecorded() {
        service.onOrderPlaced(new OrderPlaced("o9", "nobody", BigDecimal.TEN, "USD", 1));
        assertThat(mail.sent).isEmpty();
        assertThat(logs.findByEventKeyAndType("o9", NotificationType.ORDER_PLACED).orElseThrow().getStatus())
                .isEqualTo(NotificationStatus.SKIPPED);
    }

    @Test
    void mailFailureIsRecordedAndRetriedOnRedelivery() {
        mail.failing = true;
        signUp();
        NotificationLog failed = logs.findByEventKeyAndType("u1", NotificationType.WELCOME).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(failed.getError()).contains("smtp down");

        mail.failing = false;
        signUp();
        assertThat(mail.sent).hasSize(1);
        assertThat(logs.findByEventKeyAndType("u1", NotificationType.WELCOME).orElseThrow().getStatus())
                .isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void listenerParsesJsonAndDropsGarbage() {
        listeners.userSignedUp("{\"userId\":\"u2\",\"email\":\"b@example.com\",\"name\":\"Bo\",\"extra\":1}");
        assertThat(mail.sent).hasSize(1);
        listeners.userSignedUp("not json");
        assertThat(mail.sent).hasSize(1);
    }

    @Autowired
    private io.micrometer.core.instrument.MeterRegistry registry;

    @Test
    void sentAndSkippedEmailsAreCountedByTypeAndStatus() {
        double sentBefore = registry.counter("ecommerce.notifications", "type", "WELCOME", "status", "SENT").count();
        double skippedBefore = registry.counter("ecommerce.notifications", "type", "ORDER_PLACED", "status", "SKIPPED").count();
        signUp();
        service.onOrderPlaced(new OrderPlaced("o-metric", "nobody", BigDecimal.TEN, "USD", 1));
        assertThat(registry.counter("ecommerce.notifications", "type", "WELCOME", "status", "SENT").count())
                .isEqualTo(sentBefore + 1);
        assertThat(registry.counter("ecommerce.notifications", "type", "ORDER_PLACED", "status", "SKIPPED").count())
                .isEqualTo(skippedBefore + 1);
    }
}
