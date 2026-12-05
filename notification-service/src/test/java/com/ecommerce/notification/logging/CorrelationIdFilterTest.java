package com.ecommerce.notification.logging;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    private String run(String incomingHeader, MockHttpServletResponse response, AtomicReference<String> seenInChain)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (incomingHeader != null) {
            request.addHeader(CorrelationIdFilter.HEADER, incomingHeader);
        }
        FilterChain chain = (req, res) -> seenInChain.set(MDC.get(CorrelationIdFilter.MDC_KEY));
        filter.doFilter(request, response, chain);
        return seenInChain.get();
    }

    @Test
    void keepsAHarmlessIncomingIdAndEchoesIt() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String seen = run("abc-123", response, new AtomicReference<>());
        assertThat(seen).isEqualTo("abc-123");
        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isEqualTo("abc-123");
    }

    @Test
    void generatesAnIdWhenNoneIsSent() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String seen = run(null, response, new AtomicReference<>());
        assertThat(seen).isNotBlank();
        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isEqualTo(seen);
    }

    @Test
    void replacesAnIdThatCouldInjectLogLines() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String seen = run("x\nINFO fake line", response, new AtomicReference<>());
        assertThat(seen).doesNotContain("\n").isNotEqualTo("x\nINFO fake line");
    }

    @Test
    void idIsRemovedFromTheLoggingContextAfterwards() throws Exception {
        run("abc", new MockHttpServletResponse(), new AtomicReference<>());
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }
}
