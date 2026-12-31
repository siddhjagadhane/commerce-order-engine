# High-Concurrency E-Commerce Order Engine

A production-grade e-commerce backend built with **Java 21**, **Spring Boot 4.2**, **PostgreSQL 17**, **Redis 7**, **Flyway**, and **Stateless JWT Security**—engineered to prevent inventory overselling under flash-sale traffic, guarantee idempotent order placement, and eliminate N+1 query bottlenecks.

---

## Architecture & Tech Stack

- **Runtime & Framework:** Java 21, Spring Boot 4.2, Spring WebMVC, Spring Data JPA (Hibernate 7)
- **Database, Migrations & Concurrency:** PostgreSQL 17, Flyway (`V1`–`V9`), HikariCP connection pooling, `@Version` optimistic locking, `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) row-level locking, deterministic `productId` lock ordering
- **Idempotency & Compatibility:** Persistent `Idempotency-Key` deduplication (`idempotency_keys`) and backward-compatible customer email headers (`X-Customer-Email` and legacy `X-Customer_Email`)
- **Caching:** Redis 7 (`@Cacheable` / `@CacheEvict`) with Jackson JSON serialization and 10-minute TTL
- **Security:** Spring Security 7, stateless HMAC-SHA256 JWT authentication (`jjwt 0.12.6`), `BCrypt` hashing, role-based access control (`ROLE_ADMIN`, `ROLE_CUSTOMER`), and `DispatcherType.ERROR` + `/error` permit rules for clean validation error responses
- **API & Error Handling:** OpenAPI 3 / Swagger UI, structured error responses (`ProblemDetail` / HTTP status handling)
- **Containerization:** Multi-stage Docker build + Docker Compose with service healthchecks

---

## Database Schema Migrations (Flyway V1–V9)

PostgreSQL 17 (`ecommerce_db`, mapped to host port `5434` in Docker Compose) is versioned with Flyway migrations:

- `V1__init_schema.sql` — core `products`, `orders`, and `order_items` tables.
- `V2__create_idempotency_key.sql` — `idempotency_keys` table mapping keys to committed order IDs.
- `V3`–`V7` — incremental `products` schema evolution (`category`, `created_at`, `description`, `updated_at`, `version`).
- `V8__create_users_table.sql` & `V9__align_users_and_timestamps.sql` — `users` table and timestamp alignment with Hibernate 7 schema validation.

---

## Concurrency Benchmark: Optimistic vs. Pessimistic Locking

Tested with a 50-thread `ExecutorService` + `CountDownLatch` integration test (`OrderConcurrencyTest`) firing simultaneous checkout requests for **10 limited-edition units**:

| Locking Strategy | Succeeded Orders | Rejected (`409` Out of Stock) | Lock Conflicts | Final DB Stock |
| :--- | :---: | :---: | :---: | :---: |
| **Optimistic (`@Version`)** | 6 | 0 | 44 (`ObjectOptimisticLockingFailureException`) | 4 (unsold due to contention) |
| **Pessimistic (`SELECT ... FOR UPDATE`)** | **10** | **40** | **0** | **0 (exact sell-through)** |

---

## Quick Start

### Option 1: Run Full Stack with Docker Compose
```bash
docker compose up -d --build