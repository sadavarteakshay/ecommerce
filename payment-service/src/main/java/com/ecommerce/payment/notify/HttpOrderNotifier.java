package com.ecommerce.payment.notify;

import com.ecommerce.payment.logging.RequestIdPropagation;
import com.ecommerce.payment.auth.ServiceTokenProvider;
import com.ecommerce.payment.entities.PaymentStatus;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HttpOrderNotifier implements OrderNotifier {

    private final RestClient restClient;
    private final ServiceTokenProvider tokens;

    public HttpOrderNotifier(@Value("${clients.order-service-url}") String baseUrl, ServiceTokenProvider tokens) {
        this.restClient = RestClient.builder().baseUrl(baseUrl)
                .requestInterceptor(new RequestIdPropagation()).build();
        this.tokens = tokens;
    }

    @Override
    public void paymentStatusChanged(String orderId, PaymentStatus status) {
        restClient.put().uri("/internal/orders/{id}/payment-status", orderId)
                .headers(h -> h.setBearerAuth(tokens.getToken()))
                .body(Map.of("status", status.name()))
                .retrieve().toBodilessEntity();
    }
}
