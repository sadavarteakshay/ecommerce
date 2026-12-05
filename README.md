# ecommerce

Backend for an ecommerce platform, built as a set of Java Spring Boot microservices.

The project grows step by step: it starts with a single product catalog service and adds
authentication, persistence, search, orders, payments, messaging and deployment one
milestone at a time.

## Services

| Service | Responsibility | Status |
| --- | --- | --- |
| `product-service` | Product catalog, categories, search | Planned (M1) |
| `user-service` | Signup, login, JWT and OAuth 2 tokens | Planned (M4) |
| `order-service` | Cart and order placement | Planned (M7) |
| `payment-service` | Stripe payment links, webhooks, reconciliation | Planned (M7) |
| `notification-service` | Emails triggered by Kafka events | Planned (M8) |
| `api-gateway` | Single entry point that routes to every service | Planned (M12) |
