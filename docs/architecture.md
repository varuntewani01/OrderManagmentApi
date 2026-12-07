# Architecture

## Component view

```mermaid
flowchart TB
    Client[Client / Postman / Swagger UI]
    V1[OrderV1Controller\n/api/v1/orders]
    V2[OrderV2Controller\n/api/v2/orders]
    Service[OrderService / OrderServiceImpl]
    Idem[IdempotencyTransactionService\n@Transactional]
    OrderRepo[OrderRepository]
    IdemRepo[IdempotencyRecordRepository]
    Mapper[OrderV2Mapper\nMapStruct]
    Delivery[DeliveryService\nDemo estimate]
    Payment[PaymentService\nMock status]
    JPA[Spring Data JPA / Hibernate]
    DB[(H2 in-memory database)]

    Client --> V1
    Client --> V2
    V1 --> Service
    V2 --> Service
    V2 --> Mapper
    V2 --> Delivery
    V2 --> Payment
    Service --> OrderRepo
    Service --> IdemRepo
    Service --> Idem
    Idem --> OrderRepo
    Idem --> IdemRepo
    OrderRepo --> JPA
    IdemRepo --> JPA
    JPA --> DB
```

## Package responsibilities

| Package | Responsibility |
|---|---|
| `controller` | HTTP endpoints, request binding, response status codes, OpenAPI annotations |
| `dto` | Request and response models; keeps API contracts separate from persistence entities |
| `entity` | JPA entities and order/idempotency status enums |
| `repository` | Spring Data JPA persistence interfaces and customer-order query |
| `service` | Business operations, idempotency transaction boundary, and V2 demo services |
| `service.impl` | Order service implementation and DTO mapping |
| `exception` | Domain exceptions and centralized HTTP error translation |
| `mapper` | MapStruct mapping from the V1 response model to the V2 response model |
| `util` | Deterministic request hashing for idempotency comparisons |
| `config` | OpenAPI metadata configuration |

## Create-order flow

```mermaid
sequenceDiagram
    participant C as Client
    participant API as OrderV1Controller
    participant S as OrderServiceImpl
    participant DB as IdempotencyRecordRepository
    participant TX as IdempotencyTransactionService
    participant OR as OrderRepository

    C->>API: POST /api/v1/orders + Idempotency-Key
    API->>S: createOrder(key, request)
    S->>S: Calculate request hash
    S->>DB: Find by customerId + key
    alt Existing record with same hash
        DB-->>S: Existing SUCCESS record
        S-->>API: Deserialize stored response
    else Existing record with different hash
        DB-->>S: Existing record
        S-->>API: IdempotencyConflictException (409)
    else No existing record
        S->>TX: createOrder(key, request)
        TX->>DB: Insert PROCESSING record (unique key)
        TX->>OR: Insert order
        TX->>DB: Store order ID + response + SUCCESS
        Note over TX,OR: Both writes commit in one DB transaction
        TX-->>S: OrderResponse
        S-->>API: OrderResponse
    end
    API-->>C: 201 Created + Location + response
```

## Important design decisions

### Idempotency

- The client creates an idempotency key for each logical create-order operation and reuses it on retries.
- The database unique constraint is `(customer_id, idempotency_key)`; application pre-checks alone are not sufficient under concurrency.
- A request hash detects reuse of the same key with a different payload.
- The transactional worker writes the idempotency row, order, and stored success response in one database transaction.
- This example covers a database-only create operation. It does **not** make an external payment gateway call part of the same transaction. External side effects require provider-side idempotency and reconciliation/outbox or saga-style handling.

### API versioning

- V1 and V2 have separate controllers and response DTOs.
- Both reuse the shared `OrderService` for core order retrieval.
- V2 adds `estimatedDeliveryDate` and `paymentStatus` without changing the V1 response contract.
- `OrderV2Mapper` maps common fields; the V2 controller obtains the additional fields from separate services.

### Persistence and query pattern

- `Order` uses a composite index on `(customer_id, status, created_at DESC)` to support the demonstrated customer/status/latest-orders query.
- Customer-order listing uses Spring Data `Page` and accepts a `Pageable` request.
- `spring.data.web.pageable.max-page-size=100` caps client-requested page size.
- H2 execution plans are useful for local learning, but index selection and query plans must be rechecked on the intended production database and representative data volumes.

## Simplifications / non-production boundaries

- H2 is in-memory and is configured only for the default `dev` profile.
- `customerId` is a scalar field; there is no Customer entity or FK.
- `PaymentService` returns a fixed `PAID` value for demonstration.
- `DeliveryService` adds three calendar days to the order creation date.
- No authentication/authorization is configured.
- The get-all endpoint returns a `List`; it is not suitable for unbounded production datasets.
- Automated tests are a future improvement; manual Postman/H2 verification was used during this learning build.
