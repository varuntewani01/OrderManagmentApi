# Order Management API

A Java 17 and Spring Boot REST API demonstrating practical backend engineering patterns: versioned endpoints, request validation, consistent error responses, pagination, database indexing, idempotent order creation, and OpenAPI documentation.

> **Project scope:** This is a learning and portfolio project backed by an in-memory H2 database. It demonstrates selected production-oriented patterns, but it is not a production payment or order platform. See [Known limitations](#known-limitations).

## Features

- **Versioned REST APIs:** V1 order CRUD/status operations and a V2 order read response with additional fields.
- **Idempotent order creation:** clients send an `Idempotency-Key`; the key is scoped to a customer and protected by a database unique constraint. Repeating the same key and payload replays the stored response; reusing the key with a different payload returns `409 Conflict`.
- **Validation and error handling:** Jakarta Bean Validation and a centralized `@RestControllerAdvice` response format.
- **Pagination, filtering and sorting:** customer order listing supports status filtering and Spring Data pagination, with a maximum page size of 100.
- **Persistence:** Spring Data JPA/Hibernate with H2 for local development and JPA auditing timestamps.
- **Indexing:** composite index on `(customer_id, status, created_at DESC)` for the customer/status/latest-orders query pattern.
- **API documentation:** Springdoc OpenAPI and Swagger UI.
- **Logging:** SLF4J/Logback file logging with rolling/retention settings.
- **V2 mapping:** MapStruct maps the common V1 response fields to a separate V2 response DTO.

## Technology stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.2.0 |
| API | Spring MVC, REST, Springdoc OpenAPI 3.0.1 |
| Persistence | Spring Data JPA, Hibernate |
| Local database | H2 in-memory |
| Mapping | MapStruct 1.6.3 |
| Validation | Jakarta Bean Validation |
| Build | Maven |
| Logging | SLF4J + Logback |

## Architecture

See [docs/architecture.md](docs/architecture.md) for the component diagram, request flows, and design notes.

At a high level:

```text
HTTP client / Postman / Swagger UI
              |
       V1 / V2 Controllers
              |
          OrderService
              |
     +--------+---------+
     |                  |
 OrderRepository   IdempotencyTransactionService
     |                  |
     +--------+---------+
              |
       Spring Data JPA
              |
          H2 database
```

## Prerequisites

- JDK 17
- Maven 3.9 or later recommended
- Git

The repository uses Maven directly. The uploaded project did not include the Maven Wrapper JAR, so the incomplete wrapper scripts are intentionally not included. You can generate a complete wrapper locally with `mvn wrapper:wrapper` if desired.

## Run locally

```bash
git clone <your-repository-url>
cd order-management
mvn clean spring-boot:run
```

The `dev` profile is the default profile and configures the in-memory H2 database. No external database setup is required for local learning.

### Local URLs

| Resource | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| H2 Console | http://localhost:8080/h2-console |

H2 console connection values:

- JDBC URL: `jdbc:h2:mem:orderdb`
- User: `sa`
- Password: leave blank

The H2 database is in memory; its data is reset when the application stops.

## API overview

Base URL: `http://localhost:8080`

### V1 — `/api/v1/orders`

| Method | Endpoint | Purpose | Typical success |
|---|---|---|---|
| POST | `/api/v1/orders` | Create an order (requires `Idempotency-Key`) | `201 Created` |
| GET | `/api/v1/orders/{id}` | Retrieve one order | `200 OK` |
| GET | `/api/v1/orders` | Retrieve all orders | `200 OK` |
| PUT | `/api/v1/orders/{id}` | Update editable order fields | `200 OK` |
| DELETE | `/api/v1/orders/{id}` | Delete an order | `204 No Content` |
| PATCH | `/api/v1/orders/{id}/status` | Change order status | `200 OK` |
| GET | `/api/v1/orders/customers/{customerId}/orders` | Filter, sort and page customer orders | `200 OK` |

### V2 — `/api/v2/orders`

| Method | Endpoint | Purpose | Typical success |
|---|---|---|---|
| GET | `/api/v2/orders/{id}` | Retrieve an order with V2-only fields | `200 OK` |

V2 adds `estimatedDeliveryDate` and `paymentStatus` to the response while reusing the shared order service. The current delivery estimate is a demonstration rule of three days after order creation. The payment status is a mock value (`PAID`), not a real payment integration.

### Example create request

`POST /api/v1/orders`

Header:

```http
Idempotency-Key: order-demo-1001
Content-Type: application/json
```

Body:

```json
{
  "customerName": "Rahul",
  "productName": "Headphones",
  "customerId": 101,
  "quantity": 1,
  "amount": 4500.00
}
```

A successful request returns `201 Created`, an order response body, and a `Location` header pointing to the new order resource.

### Idempotency behaviour

- Same customer + same idempotency key + same request payload: return the previously stored response; do not create another order.
- Same customer + same key + different request payload: return `409 Conflict`.
- A new logical order must use a new idempotency key.

The key is scoped by `(customer_id, idempotency_key)` using a database unique constraint. The order and successful idempotency response are written in one transaction for this synchronous, database-only example.

### Pagination example

```http
GET /api/v1/orders/customers/101/orders?status=CONFIRMED&page=0&size=20&sort=createdAt,desc
```

Supported order statuses: `CREATED`, `CONFIRMED`, `CANCELLED`.

### Error response shape

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Order not found with id: 999",
  "fieldErrors": null
}
```

Validation errors populate `fieldErrors` with field-to-message entries. The API also handles malformed JSON/enum values, parameter type mismatches, idempotency conflicts, and unexpected exceptions.

## Postman collection

Import [`postman/Order Management API.postman_collection.json`](postman/Order%20Management%20API.postman_collection.json) into Postman.

The collection includes create, replay, conflict, get, update, status patch, customer pagination/filtering, V2 retrieval, and delete requests. It uses collection variables for the base URL, customer ID, order ID, and idempotency key.

Run the requests in order. The create request stores the returned order ID for subsequent requests. The delete request is placed last because it removes the sample order.

## Configuration

- `application.properties` contains shared settings, page-size protection, JPA defaults, and rolling logging configuration.
- `application-dev.properties` contains the local H2 connection and H2 console settings.
- The default profile is `dev` for easy local startup.
- For a real deployment, activate a separate profile, configure an external database through environment variables/secrets, disable the H2 console, and replace `ddl-auto=update` with reviewed schema migrations.
- Runtime logs are written under `logs/`; this directory is excluded from Git.

## Build

```bash
mvn clean verify
```

Run the application:

```bash
mvn spring-boot:run
```

## Known limitations and deliberate demo behaviour

- **H2 is in-memory:** data is not durable and is not intended as a production database.
- **No authentication/authorization:** endpoints are open in this learning project.
- **No Customer aggregate:** `customerId` is stored as a scalar on `Order`; there is no Customer table or foreign-key relationship. A customer with no matching orders returns an empty page.
- **V2 payment status is mocked:** `PaymentService` always returns `PAID`; no payment provider is called.
- **V2 delivery estimate is illustrative:** it adds three calendar days to `createdAt`; it is not based on a fulfilment system.
- **Get-all endpoint is unpaged:** use the customer-orders paginated endpoint for larger result sets; a general paginated list would be a sensible extension.
- **No automated business test suite is included yet:** the main feature verification described during development was performed manually using Postman and the H2 console. Add unit/integration tests before treating this as production software.
- **Database portability:** the composite index and DDL were exercised locally with H2. Verify query plans and migration behaviour against the actual target database before deployment.
- **Logging test endpoint:** `/api/dev/test-logging` is only registered under the `dev` profile and should not be exposed in a production profile.

## Suggested next improvements

1. Add automated unit and integration tests (including idempotency race tests).
2. Add a persistent database profile and Flyway/Liquibase migrations.
3. Add authentication, authorization, and customer ownership checks.
4. Add a general paginated order-list endpoint.
5. Replace the mock payment/delivery services with explicit external-service interfaces and real integrations if required.
6. Add CI validation for build, tests, formatting, and OpenAPI compatibility.

## License

No license is currently specified. Add a license file before inviting external reuse or contributions.
