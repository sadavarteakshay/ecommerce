package com.ecommerce.payment.events;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class KafkaEventPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
    private final KafkaEventPublisher publisher = new KafkaEventPublisher(template, new ObjectMapper());

    @Test
    void sendsPayloadAsJsonWithTheKey() {
        when(template.send(any(String.class), any(String.class), any(String.class)))
                .thenReturn(new CompletableFuture<SendResult<String, String>>());
        publisher.publish("some.topic", "k1", java.util.Map.of("a", 1));
        verify(template).send("some.topic", "k1", "{\"a\":1}");
    }

    @Test
    void brokerFailureIsSwallowed() {
        when(template.send(any(String.class), any(String.class), eq("{\"a\":1}")))
                .thenThrow(new IllegalStateException("broker down"));
        assertThatCode(() -> publisher.publish("t", "k", java.util.Map.of("a", 1))).doesNotThrowAnyException();
    }

    @Test
    void failedFutureIsSwallowed() {
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("timeout"));
        when(template.send(any(String.class), any(String.class), any(String.class))).thenReturn(failed);
        assertThatCode(() -> publisher.publish("t", "k", java.util.Map.of("a", 1))).doesNotThrowAnyException();
    }
}
