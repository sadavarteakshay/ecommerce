# ecommerce

[![CI](https://github.com/sadavarteakshay/ecommerce/actions/workflows/ci.yml/badge.svg)](https://github.com/sadavarteakshay/ecommerce/actions/workflows/ci.yml)

Backend for an ecommerce platform, built as a set of Java Spring Boot microservices.

The project grows step by step: it starts with a single product catalog service and adds
authentication, persistence, search, orders, payments, messaging and deployment one
milestone at a time.

## Services

| Service | Responsibility | Status |
| --- | --- | --- |
| `product-service` | Product catalog, categories, search | Done |
| `user-service` | Signup, login, JWT and OAuth 2 tokens | Done |
| `order-service` | Cart and order placement | Done |
| `payment-service` | Stripe payment links, webhooks, reconciliation | Payments, webhooks, callback and nightly reconciliation |
| `notification-service` | Emails triggered by Kafka events | Done |
| `api-gateway` | Single entry point that routes to every service | Done |

## Tech stack

- Java 21, Spring Boot 3, Maven
- MySQL 8 with Spring Data JPA and Flyway migrations
- JUnit 5, Mockito, MockMvc
- Spring Security with BCrypt, JWT and Spring Authorization Server (OAuth 2)
- Elasticsearch for product search
- Stripe (test mode) for payments
- Apache Kafka for events, Gmail SMTP for emails
- Docker, docker-compose, GitHub Actions, AWS, Kubernetes
- Logback, Spring Boot Actuator, Prometheus, Grafana

## Roadmap

Work is tracked in [milestones](https://github.com/sadavarteakshay/ecommerce/milestones).

| Milestone | Scope |
| --- | --- |
| M0 Project setup | Repository, templates, conventions |
| M1 First API | product-service REST endpoints backed by FakeStore API |
| M2 Persistence | MySQL, JPA entities, query methods, Flyway |
| M3 Testing | Mockito, MockMvc and repository tests |
| M4 User service and auth | BCrypt, JWT, OAuth 2 |
| M5 Docker and AWS | Containers, CI/CD, cloud deploy |
| M6 Search | Paging, sorting, Elasticsearch |
| M7 Orders and payments | Cart, orders, Stripe, webhooks |
| M8 Kafka | Events and notification-service |
| M9 Payment reconciliation | Signature checks, idempotency, nightly reconciliation |
| M10 Logging and monitoring | Structured logs, metrics, dashboards |
| M11 Hardening | Smaller images, full-stack compose |
| M12 Kubernetes | API gateway, manifests, cluster deploy |

## Repository layout

```
ecommerce/
├── product-service/        # one folder per Spring Boot service
├── user-service/
├── order-service/
├── payment-service/
├── notification-service/
├── api-gateway/
├── ...
├── docker-compose.yml      # local stack
├── deploy/aws/             # AWS scripts and guide (not run yet, needs an account)
├── k8s/                    # Kubernetes manifests (added in M12)
└── .github/                # templates and workflows
```

Each service is an independent Maven project, so it can be built, tested and deployed on its own.

## Running locally

Prerequisites: JDK 21, Maven 3.9+, Git, and Docker (or a local MySQL 8).

### Everything with Docker

```bash
cp .env.example .env        # optional, defaults work for local use
docker compose up --build
```

| Service | URL |
|---|---|
| **api-gateway (use this)** | http://localhost:8080 |
| product-service | http://localhost:8081/products |
| user-service | http://localhost:8082/auth/login |
| order-service | http://localhost:8083/cart (needs a bearer token) |
| payment-service | http://localhost:8084 (internal; Stripe webhook at `/webhooks/stripe`) |
| MySQL | localhost:3306 (user `root`) |
| Elasticsearch | http://localhost:9200 |
| Kafka | localhost:29092 (topics: `user.signed-up`, `order.placed`, `payment.succeeded`) |
| notification-service | http://localhost:8085/actuator/health |
| Prometheus | http://localhost:9090 |
| Grafana (dashboard "Ecommerce overview") | http://localhost:3001 (admin / admin) |
| Mailpit (caught emails) | http://localhost:8025 |

### Images

Every merge to `main` that touches a service publishes its image to GitHub Container Registry:
`ghcr.io/sadavarteakshay/ecommerce-<service-name>` (for example `ecommerce-order-service`, `ecommerce-api-gateway`)
(tags `latest` and the commit sha).

### One service from source

```bash
cd product-service           # or any other service
mvn spring-boot:run          # needs MySQL on localhost:3306, see DB_URL, DB_USERNAME, DB_PASSWORD
mvn test                     # tests use an in-memory H2 database, no MySQL needed
```

## Contributing

Every change starts as an issue, is developed on its own branch and merged through a pull
request. Branch naming and commit conventions are described in `CONTRIBUTING.md`.

### Trying the payment flow (Stripe test mode)

1. Put your Stripe **test** keys in `.env` (`STRIPE_SECRET_KEY`, and `STRIPE_WEBHOOK_SECRET` from `stripe listen`).
2. `docker compose up --build`, sign up and log in at user-service to get a token.
3. `POST /cart/items` then `POST /orders` on order-service (8083): the response has a `paymentUrl`.
4. Pay with Stripe's test card `4242 4242 4242 4242`. Forward webhooks with
   `stripe listen --forward-to localhost:8084/webhooks/stripe`; the order becomes `PAID`.

### Payment reconciliation

Every night at 02:00 (`RECONCILIATION_CRON`) payment-service compares the last 48 hours of payments with Stripe.
A payment still `PENDING` that Stripe already settled is fixed; anything else that disagrees is only reported.
Admins read the reports with `GET /reconciliation/reports` or run one now with `POST /reconciliation/run` (port 8084).

### Logs and metrics

Logs are one JSON object per line with a `requestId`. Send an `X-Request-Id` header to pick your own id; it is
returned in the response and passed to the other services, so `docker compose logs | grep <id>` follows a request.
Use `SPRING_PROFILES_ACTIVE=local` for readable lines in an IDE. Every service exposes `/actuator/prometheus`
(open without a token, so keep it on the internal network); Prometheus scrapes them and Grafana shows a starter dashboard.

### Smoke test

With the stack up, `./scripts/smoke-test.sh` (needs `curl` and `jq`) signs a customer up, logs in, creates a product with a
service token, fills a cart, places an order and checks that the welcome email reached Mailpit. The same script runs on a
GitHub runner from Actions > "Full-stack smoke test" > Run workflow.

### API gateway

Customers talk to `http://localhost:8080` only. It routes `/auth`, `/oauth2` to user-service, `/products` to product-service,
`/cart`, `/orders` to order-service, and Stripe's `/webhooks/stripe` plus `/payments/callback` to payment-service. Reading
products and signing up are open; `/cart`, `/orders`, `/reconciliation` and product writes need a bearer token, checked at the
edge and again by the receiving service. payment-service's internal API (`/payments`, `/internal/**`) is not routed at all.

### Releases

Each milestone ends on a merge commit; `./scripts/create-tags.sh` tags them `v0.1.0` ... `v0.12.0` and `v1.0.0` (the last one)
and pushes the tags. Run it once from a local clone.
