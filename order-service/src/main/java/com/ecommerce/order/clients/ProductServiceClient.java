package com.ecommerce.order.clients;

import com.ecommerce.order.logging.RequestIdPropagation;
import com.ecommerce.order.exceptions.UpstreamException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Reads products from product-service. GET /products/{id} is public, so no token is needed. */
@Component
public class ProductServiceClient implements ProductCatalog {

    private final RestClient restClient;

    public ProductServiceClient(@Value("${clients.product-service-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl)
                .requestInterceptor(new RequestIdPropagation()).build();
    }

    @Override
    public Optional<ProductInfo> findById(String productId) {
        try {
            ProductResponse body = restClient.get().uri("/products/{id}", productId)
                    .retrieve().body(ProductResponse.class);
            if (body == null) {
                return Optional.empty();
            }
            BigDecimal price = BigDecimal.valueOf(body.price).setScale(2, RoundingMode.HALF_UP);
            return Optional.of(new ProductInfo(body.id, body.title, price));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw new UpstreamException("product-service rejected the request: " + e.getStatusCode(), e);
        } catch (RestClientException e) {
            throw new UpstreamException("product-service is unavailable", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class ProductResponse {
        public String id;
        public String title;
        public double price;
    }
}
