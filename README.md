# Order Processing Microservices

A microservices-based order processing system demonstrating service discovery, centralized configuration, the database-per-service pattern, and synchronous inter-service communication with Feign clients.

## Architecture

```
                ┌────────────────┐
                │  Eureka Server  │  (service registry, :8761)
                └────────┬────────┘
                         │
          ┌──────────────┼──────────────┬──────────────┐
          │              │              │              │
   product-service  inventory-service  payment-service  order-service
       (:8081)          (:8082)           (:8083)         (:8084)
                                                              │
                                              Feign calls → product, inventory, payment

                ┌────────────────┐
                │ Config Server   │  (centralized config, :8888)
                └────────────────┘
```

Each service owns its own database (database-per-service pattern, H2 in-memory by default, MySQL profile available) and registers itself with Eureka for discovery. `order-service` orchestrates the order workflow by calling the other three services through declarative Feign clients.

## Modules

| Module               | Port | Responsibility                                              |
|----------------------|------|---------------------------------------------------------------|
| `config-server`      | 8888 | Serves shared configuration to all services                  |
| `eureka-server`      | 8761 | Service registry / discovery                                 |
| `product-service`    | 8081 | Product catalog CRUD                                          |
| `inventory-service`  | 8082 | Stock levels per product, reserve/reduce stock                |
| `payment-service`    | 8083 | Simulated payment processing                                   |
| `order-service`      | 8084 | Orchestrates order creation across the other three services   |

## Order Flow

1. Client calls `POST /api/orders` on `order-service` with `productId` and `quantity`.
2. `order-service` calls `product-service` (Feign) to fetch product details and price.
3. `order-service` calls `inventory-service` (Feign) to confirm stock availability, then reduces stock.
4. `order-service` calls `payment-service` (Feign) to process payment for the computed total.
5. Order is persisted with status `CONFIRMED` or `FAILED` depending on the payment result.

## Tech Stack

Java 17 - Spring Boot 3 - Spring Cloud 2023.0.1 - Netflix Eureka - Spring Cloud Config - Spring Cloud OpenFeign - Spring Data JPA - H2 / MySQL - Maven (multi-module)

## Configuration Structure

`config-server` runs in `native` profile and serves files out of `config-server/src/main/resources/config-repo/`:

```
config-repo/
├── application.yml          # shared by every service: Eureka URL, instance settings,
│                              management endpoint exposure, logging levels
├── product-service.yml       # port 8081, H2 productdb, JPA settings
├── inventory-service.yml     # port 8082, H2 inventorydb, JPA settings
├── payment-service.yml       # port 8083, H2 paymentdb, JPA settings
└── order-service.yml         # port 8084, H2 orderdb, JPA settings, Feign client timeouts
```

Spring Cloud Config's native backend matches files by `spring.application.name`, so each
service only ever sees `application.yml` plus its own `<service-name>.yml`, merged together
(its own file wins on overlapping keys). Each service's local `src/main/resources/application.yml`
is intentionally minimal — just its `spring.application.name`, the `spring.config.import` pointer
to `config-server`, and a couple of fallback values (port, Eureka URL) used only if the config
server happens to be unreachable at startup.

To change a service's port, datasource, or add new shared settings, edit the relevant file in
`config-repo/` rather than the service's own `application.yml`.

## Running Locally

Build everything from the root:

```bash
mvn clean install
```

Start services **in this order** (each in its own terminal):

```bash
cd config-server     && mvn spring-boot:run
cd eureka-server      && mvn spring-boot:run
cd product-service    && mvn spring-boot:run
cd inventory-service  && mvn spring-boot:run
cd payment-service    && mvn spring-boot:run
cd order-service      && mvn spring-boot:run
```

Eureka dashboard: `http://localhost:8761`

## Sample Flow

```bash
# 1. Create a product
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Wireless Mouse","description":"Ergonomic mouse","price":799.0}'

# 2. Add stock for that product (assume id=1)
curl -X POST http://localhost:8082/api/inventory \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":50}'

# 3. Place an order
curl -X POST http://localhost:8084/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}'
```

## Notes

This is a portfolio/learning project built to demonstrate microservices fundamentals: service discovery, externalized configuration, inter-service communication, and database-per-service design. It intentionally omits an API Gateway and centralized auth/rate-limiting to keep the focus on the core patterns — natural next steps for extending it.
