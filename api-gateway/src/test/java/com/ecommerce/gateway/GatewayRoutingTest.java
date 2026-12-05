package com.ecommerce.gateway;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** Starts the real gateway with every service replaced by one stub HTTP server that records what reaches it. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayRoutingTest {

    private static HttpServer stub;
    private static final List<String> received = new CopyOnWriteArrayList<>();

    @BeforeAll
    static void startStub() throws IOException {
        stub = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        stub.createContext("/", exchange -> {
            String id = exchange.getRequestHeaders().getFirst("X-Request-Id");
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            received.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()
                    + " id=" + id + " auth=" + (auth != null));
            byte[] body = "stub".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        stub.start();
    }

    @AfterAll
    static void stopStub() {
        stub.stop(0);
    }

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        String url = "http://localhost:" + stub.getAddress().getPort();
        registry.add("services.user", () -> url);
        registry.add("services.product", () -> url);
        registry.add("services.order", () -> url);
        registry.add("services.payment", () -> url);
    }

    @Autowired
    private WebTestClient client;

    @MockBean
    private ReactiveJwtDecoder jwtDecoder;

    @BeforeEach
    void reset() {
        received.clear();
        Jwt jwt = Jwt.withTokenValue("good").header("alg", "none").subject("u1")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
        when(jwtDecoder.decode("good")).thenReturn(Mono.just(jwt));
        when(jwtDecoder.decode(anyString())).thenAnswer(inv ->
                "good".equals(inv.getArgument(0)) ? Mono.just(jwt) : Mono.error(new org.springframework.security.oauth2.jwt.BadJwtException("bad")));
    }

    @Test
    void productListIsPublicAndForwarded() {
        client.get().uri("/products").exchange().expectStatus().isOk().expectBody(String.class).isEqualTo("stub");
        org.assertj.core.api.Assertions.assertThat(received).hasSize(1).first().asString().startsWith("GET /products");
    }

    @Test
    void orderRoutesNeedATokenAtTheEdge() {
        client.get().uri("/orders").exchange().expectStatus().isUnauthorized();
        client.get().uri("/cart").header("Authorization", "Bearer forged").exchange().expectStatus().isUnauthorized();
        org.assertj.core.api.Assertions.assertThat(received).isEmpty();
    }

    @Test
    void validTokenIsForwardedToTheService() {
        client.get().uri("/orders").header("Authorization", "Bearer good").exchange().expectStatus().isOk();
        org.assertj.core.api.Assertions.assertThat(received).hasSize(1).first().asString().contains("auth=true");
    }

    @Test
    void writingProductsNeedsATokenButReadingDoesNot() {
        client.post().uri("/products").exchange().expectStatus().isUnauthorized();
        org.assertj.core.api.Assertions.assertThat(received).isEmpty();
    }

    @Test
    void signupAndStripeWebhookAreOpen() {
        client.post().uri("/auth/signup").exchange().expectStatus().isOk();
        client.post().uri("/webhooks/stripe").exchange().expectStatus().isOk();
        client.get().uri("/payments/callback/success?session_id=x").exchange().expectStatus().isOk();
        org.assertj.core.api.Assertions.assertThat(received).hasSize(3);
    }

    @Test
    void internalAndPaymentApisAreNeverReachableThroughTheGateway() {
        client.post().uri("/payments").header("Authorization", "Bearer good").exchange().expectStatus().isNotFound();
        client.put().uri("/internal/orders/o1/payment-status").header("Authorization", "Bearer good")
                .exchange().expectStatus().isNotFound();
        client.get().uri("/payments/order/o1").header("Authorization", "Bearer good").exchange().expectStatus().isNotFound();
        org.assertj.core.api.Assertions.assertThat(received).isEmpty();
    }

    @Test
    void harmlessRequestIdIsKeptAndEchoed() {
        client.get().uri("/products").header("X-Request-Id", "my-id-1").exchange()
                .expectHeader().valueEquals("X-Request-Id", "my-id-1");
        org.assertj.core.api.Assertions.assertThat(received.get(0)).contains("id=my-id-1");
    }

    @Test
    void missingOrUnsafeRequestIdIsReplacedByAGeneratedOne() {
        client.get().uri("/products").exchange().expectHeader().exists("X-Request-Id");
        client.get().uri("/products").header("X-Request-Id", "bad id with spaces").exchange().expectHeader()
                .value("X-Request-Id", v -> org.assertj.core.api.Assertions.assertThat(v).doesNotContain(" "));
        org.assertj.core.api.Assertions.assertThat(received).noneMatch(s -> s.contains("bad id"));
    }

    @Test
    void healthEndpointIsOpen() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk();
    }
}
