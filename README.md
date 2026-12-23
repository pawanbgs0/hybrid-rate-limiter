# Hybrid Rate Limiter

A Java and Spring Boot backend project for configurable API throttling. It implements local in-memory and shared Redis rate-limiting strategies behind a common interface, so applications can choose between fast process-local decisions and distributed rate enforcement.

**Java 17 · Spring Boot 3.1 · Redis 7 · Lua · Micrometer · JUnit 5 · Testcontainers**

> **Branch guide:** `main` contains the earlier hybrid implementation, including an HTTP request filter and dynamic algorithm selection. [`develop`](https://github.com/pawanbgs0/hybrid-rate-limiter/tree/develop) contains the latest rule-based engine, fallback handling, metrics, and expanded tests. The examples and architecture below refer to the `develop` branch.

## Why this project

A single request counter works for one application instance, but a distributed backend needs to reason about concurrent requests, shared limits, burst traffic, and failures of the rate-limiting infrastructure itself.

The project explores the trade-offs between:

- **Throughput and precision:** local fixed-window and token-bucket algorithms versus Redis-backed counters.
- **Availability and protection:** what an application should do when its rate-limiting dependency is unavailable.
- **Extensibility:** selecting different algorithms through a common interface without coupling the HTTP layer to their implementations.
- **Operability:** modifying configuration at runtime and inspecting decisions, errors, and latency through application metrics.

## Features

| Capability | Implementation |
| --- | --- |
| Fixed window | In-memory counter per scope, reset after the configured window |
| Token bucket | In-memory bucket with configurable capacity and refill rate |
| Distributed token bucket | Redis hash storing token state and timestamp; Lua performs refill, decision, persistence, and expiry in one execution |
| Scope resolution | IP, user, API path/method, or principal; named rules resolve a request context into a rate-limit key |
| Algorithm switching | Runtime global configuration snapshots and a common strategy registry |
| Rule orchestration | Evaluates configured rules in sequence and rejects immediately when a rule blocks |
| Fallback | Wrapper for primary/fallback decisions with configurable fail-open/fail-closed behavior on exceptions |
| Observability | Micrometer counters and timers exposed through Spring Boot Actuator |
| Integration | REST decision endpoint and configuration/rule-management endpoints; Spring Boot auto-configuration for reusable components |

Rule management and algorithm routing are implemented. The underlying strategies currently read the global configuration snapshot; independent numeric thresholds per rule are a follow-up item.

## Architecture

```mermaid
flowchart TD
    A[Client / calling service] --> B[RateLimiterController]
    B --> C[RateLimiterService]
    C -->|Global limiting| D[DynamicRateLimiter]
    C -->|Rule-based limiting| E[RateLimiterEngine]
    E --> F[RuleBasedKeyResolver]
    E --> G[RateLimiterRegistry]
    G --> H[FallbackEnabledRateLimiter]
    D --> I[Fixed window / token bucket strategies]
    H --> I
    I --> J[In-memory state]
    I --> K[Redis token bucket]
    K --> L[Atomic Lua script]
    L --> M[(Redis)]
    N[Configuration / rule APIs] --> O[Runtime snapshots]
    O --> C
    O --> D
    O --> E
    C --> P[Micrometer metrics]
    I --> P
    B --> Q[200 or 429 + rate-limit headers]
```

The HTTP layer converts input into a `RateLimitContext`. The service selects global or rule-based limiting, and the chosen strategy produces a `RateLimitDecision`. The controller translates that decision into the response status and headers. The core strategy interface does not depend on HTTP response handling.

### Distributed consistency

A Redis token bucket stores two values in a hash: the remaining tokens and the last refill timestamp. One Lua script reads the state, replenishes tokens based on elapsed time, consumes a token when available, persists the result, and applies expiry. Executing these operations together prevents concurrent requests from independently reading and updating the same bucket.

The key factory uses Redis hash tags to keep keys belonging to the same rule and scope in one cluster slot:

```text
rl:{IP_LIMIT:192.0.2.10}:tokens
rl:{IP_LIMIT:192.0.2.10}:counter
rl:{IP_LIMIT:192.0.2.10}:window
```

Redis provides shared bucket state across replicas; the in-memory implementations use a `ConcurrentHashMap` and synchronize on individual entries, so their state is local to each JVM.

## Getting started

### Requirements

- Java 17
- Maven 3.x
- Redis 7 (Docker can be used to run Redis locally and is needed for Testcontainers integration tests)

### Run the latest implementation locally

```bash
git clone https://github.com/pawanbgs0/hybrid-rate-limiter.git
cd hybrid-rate-limiter
git checkout develop

# Start a local Redis instance (skip if Redis is already running).
docker run --rm --name hrl-redis -p 127.0.0.1:6379:6379 redis:7

# In a separate terminal:
mvn spring-boot:run
```

The application uses port **8080**, Redis defaults to **localhost:6379**, and the provided configuration exposes management endpoints on **9090**. The source configuration is in [application.yml](https://github.com/pawanbgs0/hybrid-rate-limiter/blob/develop/src/main/resources/application.yml).

For a remote Redis instance in a development environment, use the standard Spring Boot properties `SPRING_DATA_REDIS_HOST` and `SPRING_DATA_REDIS_PORT`; do not commit credentials to the repository.

### Request a rate-limit decision

```bash
curl -i -X POST http://localhost:8080/ratelimiter/limits \
  -H 'Content-Type: application/json' \
  -d '{
    "principal": "demo-principal",
    "ip": "192.0.2.10",
    "userId": "demo-user",
    "path": "/api/orders",
    "method": "GET"
  }'
```

The endpoint returns `200 OK` for an allowed request or `429 Too Many Requests` for a blocked request. Responses include the following header names:

- `X-RateLimit-Limit`
- `X-RateLimit-Remaining`
- `X-RateLimit-Reset` (epoch seconds)
- `Retry-After` when the request is blocked

Repeat the call with the same context to explore the configured quotas and refill behavior.

## REST API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/ratelimiter/limits` | Evaluate a request context |
| GET | `/ratelimiter/config` | Get current global configuration |
| PUT / PATCH | `/ratelimiter/config` | Replace or partially update global configuration |
| GET / POST | `/ratelimiter/rules` | List or create rules |
| GET / PUT / PATCH / DELETE | `/ratelimiter/rules/{name}` | Read, modify, or remove a named rule |

Example read-only calls:

```bash
curl -s http://localhost:8080/ratelimiter/config
curl -s http://localhost:8080/ratelimiter/rules
curl -s http://localhost:9090/actuator/health
curl -s http://localhost:9090/actuator/prometheus
```

## Configuration and reliability

- The supplied YAML selects `REDIS_TOKEN_BUCKET` globally and enables rule-based limiting.
- Global configuration and rule lists are held as immutable snapshots referenced through `volatile` fields, allowing an update to replace a snapshot in a running JVM.
- Rule-based decisions use the algorithm registry rather than creating separate HTTP handlers for each strategy.
- The fallback wrapper distinguishes a normal denial from an exception thrown by the primary limiter. Depending on the fail-open flag, a dependency failure can result in a fallback decision or a fail-closed denial.
- Runtime configuration is process-local; a centralized configuration store would be needed to keep policy changes synchronized across multiple services or replicas.

## Observability

Micrometer records the following metric families:

| Metric | Purpose |
| --- | --- |
| `rate_limiter.decisions` | Allowed and blocked decisions, tagged by rule, algorithm and result |
| `rate_limiter.redis.latency` | Redis operation duration by algorithm |
| `rate_limiter.in_memory.latency` | In-memory operation duration by algorithm |
| `rate_limiter.errors` | Error counts by rule, algorithm and error type |

These metrics help compare how the strategies behave under different workloads and investigate dependency failures.

## Tests

```bash
mvn test
```

The `develop` branch includes 19 test classes covering in-memory algorithms, Redis token bucket integration, cluster slot key generation, algorithm switching, fallback, auto-configuration, rule resolution, response headers and metrics. The Redis integration tests use Testcontainers.

## Source map

```text
src/main/java/com/example/ratelimiter/
├── autoconfigure/    # Spring Boot bean and config wiring
├── core/
│   ├── engine/      # Rule evaluation and orchestration
│   ├── impl/        # In-memory / Redis strategies and fallback
│   ├── key/         # Scope resolution
│   ├── registry/    # Strategy selection
│   ├── service/     # Global versus rule-based decision
│   └── snapshot/    # Runtime configuration state
├── metrics/         # Micrometer instrumentation
└── web/             # Controllers, DTOs, and config APIs
src/main/resources/scripts/
└── redis_token_bucket.lua

src/test/java/       # Unit and integration test code
```

## Current scope and next steps

This is a personal backend engineering project, not a production deployment. Areas for further work include fully independent per-rule quota enforcement, consistent refill-rate unit conversion in configuration updates, concurrent/persistent configuration updates, lifecycle cleanup for local counters, and explicit dependency outage tests under load. Before exposing the service publicly, add authentication and authorization to configuration endpoints and verify security and operational behavior. Benchmark numbers and production availability guarantees are intentionally not claimed.

