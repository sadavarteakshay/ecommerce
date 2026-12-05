package com.ecommerce.order.clients;

import com.ecommerce.order.logging.RequestIdPropagation;
import com.ecommerce.order.auth.ServiceTokenProvider;
import com.ecommerce.order.exceptions.UpstreamException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PaymentServiceClient implements PaymentClient {

    private final RestClient restClient;
    private final ServiceTokenProvider tokens;

    public PaymentServiceClient(@Value("${clients.payment-service-url}") String baseUrl, ServiceTokenProvider tokens) {
        this.restClient = RestClient.builder().baseUrl(baseUrl)
                .requestInterceptor(new RequestIdPropagation()).build();
        this.tokens = tokens;
    }

    @Override
    public PaymentInfo createPayment(String orderId, String userId, BigDecimal amount, String currency) {
        try {
            PaymentResponse body = restClient.post().uri("/payments")
                    .headers(h -> h.setBearerAuth(tokens.getToken()))
                    .body(Map.of("orderId", orderId, "userId", userId, "amount", amount, "currency", currency,
                            "description", "Order " + orderId))
                    .retrieve().body(PaymentResponse.class);
            return new PaymentInfo(body.status, body.paymentUrl);
        } catch (RestClientException e) {
            throw new UpstreamException("payment-service could not create the payment", e);
        }
    }

    @Override
    public Optional<PaymentInfo> findByOrderId(String orderId) {
        try {
            PaymentResponse body = restClient.get().uri("/payments/order/{id}", orderId)
                    .headers(h -> h.setBearerAuth(tokens.getToken()))
                    .retrieve().body(PaymentResponse.class);
            return Optional.of(new PaymentInfo(body.status, body.paymentUrl));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw new UpstreamException("payment-service rejected the request: " + e.getStatusCode(), e);
        } catch (RestClientException e) {
            throw new UpstreamException("payment-service is unavailable", e);
        }
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    static class PaymentResponse {
        public String status;
        public String paymentUrl;
    }
}
