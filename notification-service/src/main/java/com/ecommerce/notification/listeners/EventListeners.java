package com.ecommerce.notification.listeners;

import com.ecommerce.notification.events.OrderPlaced;
import com.ecommerce.notification.events.PaymentSucceeded;
import com.ecommerce.notification.events.UserSignedUp;
import com.ecommerce.notification.services.NotificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reads the three topics. A message that is not valid JSON is logged and dropped; retrying it would never help. */
@Component
public class EventListeners {

    private static final Logger log = LoggerFactory.getLogger(EventListeners.class);

    private final NotificationService notifications;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public EventListeners(NotificationService notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = "user.signed-up")
    public void userSignedUp(String message) {
        parse(message, UserSignedUp.class, notifications::onUserSignedUp);
    }

    @KafkaListener(topics = "order.placed")
    public void orderPlaced(String message) {
        parse(message, OrderPlaced.class, notifications::onOrderPlaced);
    }

    @KafkaListener(topics = "payment.succeeded")
    public void paymentSucceeded(String message) {
        parse(message, PaymentSucceeded.class, notifications::onPaymentSucceeded);
    }

    private <T> void parse(String message, Class<T> type, java.util.function.Consumer<T> handler) {
        T event;
        try {
            event = mapper.readValue(message, type);
        } catch (JsonProcessingException e) {
            log.error("Dropping unreadable {} message: {}", type.getSimpleName(), e.getOriginalMessage());
            return;
        }
        handler.accept(event);
    }
}
