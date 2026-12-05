package com.ecommerce.payment.events;

/** Something that happened, to be sent to Kafka once the database change is committed. */
public record DomainEvent(String topic, String key, Object payload) {
}
