package com.ecommerce.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The public surface of the shop. Each service keeps checking tokens for itself too (defence in depth),
 * the gateway just refuses unauthenticated calls to private routes before they travel any further.
 */
@Configuration
public class GatewayRoutes {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${services.user}") String user,
                               @Value("${services.product}") String product,
                               @Value("${services.order}") String order,
                               @Value("${services.payment}") String payment) {
        return builder.routes()
                // sign up, log in, OAuth2 token and key endpoints
                .route("user-service", r -> r.path("/auth/**", "/oauth2/**", "/.well-known/**").uri(user))
                .route("product-service", r -> r.path("/products", "/products/**").uri(product))
                .route("order-service", r -> r.path("/cart", "/cart/**", "/orders", "/orders/**").uri(order))
                // called by Stripe and by the customer's browser, so they carry no token. Only these paths
                // of payment-service are public: its /payments API and /internal calls are never routed.
                .route("payment-public", r -> r.path("/webhooks/stripe", "/payments/callback/**").uri(payment))
                .route("payment-admin", r -> r.path("/reconciliation/**").uri(payment))
                .build();
    }
}
