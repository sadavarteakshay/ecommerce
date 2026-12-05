package com.ecommerce.payment.events;

/** Sends an event to the message broker. An interface so tests do not need Kafka. */
public interface EventPublisher {

    void publish(String topic, String key, Object payload);
}
