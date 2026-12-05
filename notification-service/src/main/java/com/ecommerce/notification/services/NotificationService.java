package com.ecommerce.notification.services;

import com.ecommerce.notification.entities.NotificationLog;
import com.ecommerce.notification.entities.NotificationStatus;
import com.ecommerce.notification.entities.NotificationType;
import com.ecommerce.notification.entities.UserContact;
import com.ecommerce.notification.events.OrderPlaced;
import com.ecommerce.notification.events.PaymentSucceeded;
import com.ecommerce.notification.events.UserSignedUp;
import com.ecommerce.notification.mail.EmailSender;
import com.ecommerce.notification.repositories.NotificationLogRepository;
import com.ecommerce.notification.repositories.UserContactRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Turns events into emails. Kafka delivers at least once, so every email is recorded under
 * (event key, type) and an email that was already SENT is never sent again.
 * A mail failure is recorded, not thrown, so one bad address cannot block the topic.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final UserContactRepository contacts;
    private final NotificationLogRepository logs;
    private final EmailSender emailSender;
    private final MeterRegistry meterRegistry;

    public NotificationService(UserContactRepository contacts, NotificationLogRepository logs,
                               EmailSender emailSender, MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.contacts = contacts;
        this.logs = logs;
        this.emailSender = emailSender;
    }

    public void onUserSignedUp(UserSignedUp event) {
        contacts.save(new UserContact(event.userId(), event.email(), event.name()));
        deliver(event.userId(), NotificationType.WELCOME, event.email(), "Welcome to our shop",
                "Hi " + event.name() + ",\n\nYour account is ready. Happy shopping!\n");
    }

    public void onOrderPlaced(OrderPlaced event) {
        UserContact contact = contacts.findById(event.userId()).orElse(null);
        String subject = "We received your order " + shortId(event.orderId());
        String body = contact == null ? null
                : "Hi " + contact.getName() + ",\n\nThanks for your order " + event.orderId() + " ("
                + event.itemCount() + " item(s), total " + event.totalAmount() + " " + event.currency()
                + ").\nWe will confirm it as soon as the payment arrives.\n";
        deliver(event.orderId(), NotificationType.ORDER_PLACED, contact, subject, body);
    }

    public void onPaymentSucceeded(PaymentSucceeded event) {
        UserContact contact = contacts.findById(event.userId()).orElse(null);
        String subject = "Payment received for order " + shortId(event.orderId());
        String body = contact == null ? null
                : "Hi " + contact.getName() + ",\n\nWe received your payment of " + event.amount() + " "
                + event.currency() + " for order " + event.orderId() + ". Thank you!\n";
        deliver(event.orderId(), NotificationType.PAYMENT_CONFIRMED, contact, subject, body);
    }

    private void deliver(String eventKey, NotificationType type, UserContact contact, String subject, String body) {
        if (contact == null) {
            // Happens when the sign-up event has not been seen (e.g. user signed up before this service existed).
            record(eventKey, type, null, subject, NotificationStatus.SKIPPED, "no email address known for the user");
            return;
        }
        deliver(eventKey, type, contact.getEmail(), subject, body);
    }

    private void deliver(String eventKey, NotificationType type, String to, String subject, String body) {
        NotificationLog existing = logs.findByEventKeyAndType(eventKey, type).orElse(null);
        if (existing != null && existing.getStatus() == NotificationStatus.SENT) {
            log.debug("Already sent {} for {}, ignoring duplicate", type, eventKey);
            return;
        }
        try {
            emailSender.send(to, subject, body);
            record(existing, eventKey, type, to, subject, NotificationStatus.SENT, null);
        } catch (RuntimeException e) {
            log.warn("Could not send {} to {}: {}", type, to, e.getMessage());
            record(existing, eventKey, type, to, subject, NotificationStatus.FAILED, truncate(e.getMessage()));
        }
    }

    private void record(String eventKey, NotificationType type, String to, String subject,
                        NotificationStatus status, String error) {
        record(logs.findByEventKeyAndType(eventKey, type).orElse(null), eventKey, type, to, subject, status, error);
    }

    private void record(NotificationLog existing, String eventKey, NotificationType type, String to, String subject,
                        NotificationStatus status, String error) {
        NotificationLog entry = existing != null ? existing : new NotificationLog();
        entry.setEventKey(eventKey);
        entry.setType(type);
        entry.setRecipient(to);
        entry.setSubject(subject);
        entry.setStatus(status);
        entry.setError(error);
        logs.save(entry);
        meterRegistry.counter("ecommerce.notifications", "type", type.name(), "status", status.name()).increment();
    }

    private static String shortId(String id) {
        return id.length() > 8 ? id.substring(0, 8) : id;
    }

    private static String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 900 ? message.substring(0, 900) : message;
    }
}
