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
├── ...
├── docker-compose.yml      # local stack (added in M5)
├── k8s/                    # Kubernetes manifests (added in M12)
└── .github/                # templates and workflows
```

Each service is an independent Maven project, so it can be built, tested and deployed on its own.

## Running locally

Prerequisites: JDK 21, Maven 3.9+, Git. Docker and MySQL are needed from later milestones.

```bash
git clone https://github.com/sadavarteakshay/ecommerce.git
cd ecommerce/<service-name>
./mvnw spring-boot:run
```

Service-specific setup will be added here as each service lands.

## Contributing

Every change starts as an issue, is developed on its own branch and merged through a pull
request. Branch naming and commit conventions are described in `CONTRIBUTING.md`.
