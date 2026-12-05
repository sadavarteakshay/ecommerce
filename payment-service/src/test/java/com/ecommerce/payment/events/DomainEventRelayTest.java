package com.ecommerce.payment.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class DomainEventRelayTest {

    private final EventPublisher publisher = mock(EventPublisher.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final DomainEventRelay relay = new DomainEventRelay(publisher, registry);

    @Test
    void relaysToKafkaAndCountsPerTopic() {
        relay.relay(new DomainEvent("some.topic", "k1", "payload"));
        relay.relay(new DomainEvent("some.topic", "k2", "payload"));
        relay.relay(new DomainEvent("other.topic", "k3", "payload"));

        verify(publisher).publish("some.topic", "k1", "payload");
        assertThat(registry.counter("ecommerce.events", "topic", "some.topic").count()).isEqualTo(2.0);
        assertThat(registry.counter("ecommerce.events", "topic", "other.topic").count()).isEqualTo(1.0);
    }
}
