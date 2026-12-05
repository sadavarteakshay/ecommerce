package com.ecommerce.payment.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

class RequestIdPropagationTest {

    private final RequestIdPropagation interceptor = new RequestIdPropagation();

    @AfterEach
    void clean() {
        MDC.clear();
    }

    @Test
    void currentRequestIdIsAddedToTheOutgoingCall() throws Exception {
        MDC.put(CorrelationIdFilter.MDC_KEY, "req-42");
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://x/y"));
        ClientHttpResponse response = interceptor.intercept(request, new byte[0],
                (r, b) -> new MockClientHttpResponse(new byte[0], 200));
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(request.getHeaders().getFirst(CorrelationIdFilter.HEADER)).isEqualTo("req-42");
    }

    @Test
    void nothingIsAddedWhenThereIsNoCurrentRequest() throws Exception {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://x/y"));
        interceptor.intercept(request, new byte[0], (r, b) -> new MockClientHttpResponse(new byte[0], 200));
        assertThat(request.getHeaders()).doesNotContainKey(CorrelationIdFilter.HEADER);
    }
}
