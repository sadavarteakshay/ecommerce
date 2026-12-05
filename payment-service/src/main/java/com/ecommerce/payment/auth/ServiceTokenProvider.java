package com.ecommerce.payment.auth;

import com.ecommerce.payment.logging.RequestIdPropagation;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Gets an OAuth2 client-credentials token from user-service so this service can call others. Cached until near expiry. */
@Component
public class ServiceTokenProvider {

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant expiresAt = Instant.EPOCH;

    public ServiceTokenProvider(@Value("${clients.user-service-url}") String userServiceUrl,
                                @Value("${oauth.service-client-id:service-client}") String clientId,
                                @Value("${oauth.service-client-secret}") String clientSecret) {
        this.restClient = RestClient.builder().baseUrl(userServiceUrl)
                .requestInterceptor(new RequestIdPropagation()).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getToken() {
        if (token == null || Instant.now().isAfter(expiresAt.minus(Duration.ofSeconds(30)))) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            @SuppressWarnings("unchecked")
            Map<String, Object> body = restClient.post().uri("/oauth2/token")
                    .headers(h -> h.setBasicAuth(clientId, clientSecret))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form).retrieve().body(Map.class);
            token = (String) body.get("access_token");
            expiresAt = Instant.now().plusSeconds(((Number) body.getOrDefault("expires_in", 300)).longValue());
        }
        return token;
    }
}
