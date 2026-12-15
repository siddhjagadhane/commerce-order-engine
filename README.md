# High-Concurrency E-Commerce Order Engine

A production-grade e-commerce backend built with **Java 21**, **Spring Boot 4.2**, **PostgreSQL 17**, **Redis 7**, and **Stateless JWT Security**—engineered to prevent inventory overselling under flash-sale traffic and eliminate N+1 query bottlenecks.

---

## Architecture & Tech Stack

- **Runtime & Framework:** Java 21, Spring Boot 4.2, Spring WebMVC, Spring Data JPA (Hibernate 7)
- **Database & Concurrency:** PostgreSQL 17, HikariCP connection pooling, `@Version` optimistic locking, `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) row-level locking, deterministic `productId` lock ordering
- **Caching:** Redis 7 (`@Cacheable` / `@CacheEvict`) with Jackson JSON serialization and 10-minute TTL
- **Security:** Spring Security 7, stateless HMAC-SHA256 JWT authentication (`jjwt 0.12.6`), `BCrypt` hashing, role-based access control (`ROLE_ADMIN`, `ROLE_CUSTOMER`)
- **API & Error Handling:** OpenAPI 3 / Swagger UI, RFC 9457 `ProblemDetail` structured error responses
- **Containerization:** Multi-stage Docker build + Docker Compose with service healthchecks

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
docker compose up --build