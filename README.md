# RideFlow

Distributed ride-hailing platform built with Spring Boot microservices, Kafka, Redis, PostgreSQL, Docker, and Kubernetes.

## Demo

End-to-end ride flow — rider requests, driver matches and progresses the trip, live status
and payment update in real time — plus the aggregated Swagger UI and a distributed trace.

![RideFlow demo](docs/images/demo.gif)

> Recording instructions: [`docs/DEMO.md`](docs/DEMO.md).

## Screenshots

|  |  |
|---|---|
| **Landing** | **Sign up / Sign in** |
| ![Landing page](docs/images/landing.png) | ![Auth page](docs/images/auth.png) |
| **Rider dashboard** — live fare estimate & trip tracking | **Driver dashboard** — go online & progress trips |
| ![Rider dashboard](docs/images/rider-dashboard.png) | ![Driver dashboard](docs/images/driver-dashboard.png) |

## Architecture

```mermaid
flowchart TB
    subgraph client[Client]
        WEB[React + Vite Web App]
    end

    WEB -->|HTTPS / JWT| GW[API Gateway<br/>Spring Cloud Gateway + RBAC]

    subgraph svc[Microservices]
        AUTH[auth-service]
        USER[user-service]
        DRIVER[driver-service]
        TRIP[trip-service]
        LOC[location-service]
        MATCH[matching-service]
        PRICE[pricing-service]
        PAY[payment-service]
        NOTIF[notification-service]
    end

    GW --> AUTH & USER & DRIVER & TRIP & LOC & PRICE & PAY & NOTIF

    TRIP -. circuit breaker .-> PRICE

    subgraph infra[Infrastructure]
        KAFKA[(Apache Kafka)]
        REDIS[(Redis GEO)]
        PG[(PostgreSQL<br/>schema per service)]
    end

    TRIP -->|ride.requested| KAFKA
    KAFKA -->|ride.requested| MATCH
    MATCH -->|driver.matched| KAFKA
    KAFKA -->|driver.matched| TRIP & NOTIF
    TRIP -->|trip.state.changed| KAFKA
    KAFKA -->|trip.state.changed| PAY & NOTIF & LOC
    PAY -->|payment.completed| KAFKA
    KAFKA -->|payment.completed| NOTIF

    LOC <--> REDIS
    MATCH <--> REDIS
    AUTH & USER & DRIVER & TRIP & PAY & NOTIF <--> PG

    subgraph obs[Observability]
        PROM[Prometheus]
        GRAF[Grafana]
    end
    PROM -.scrape /actuator/prometheus.-> svc
    GRAF --> PROM
```

**High level:** a React SPA talks to a single **API Gateway** that verifies JWTs and enforces role-based access, then routes to 10 stateless Spring Boot services. Services communicate synchronously via REST and asynchronously via **Kafka** events. **Redis** backs real-time geo-matching; **PostgreSQL** (schema-per-service) is the source of truth. **Prometheus + Grafana** provide metrics and dashboards.

## Services

| Service | Port | Description |
|---------|------|-------------|
| api-gateway | 8080 | Spring Cloud Gateway + JWT auth |
| trip-service | 8081 | Full trip lifecycle state machine |
| location-service | 8082 | Driver GPS tracking via Redis GEO |
| matching-service | 8083 | Real-time driver matching via Kafka |
| auth-service | 8084 | JWT register/login |
| user-service | 8085 | Rider profiles |
| driver-service | 8086 | Driver profiles & vehicle info |
| pricing-service | 8087 | Fare estimation with surge pricing |
| payment-service | 8088 | Payment processing + transactional outbox |
| notification-service | 8089 | Push notification dispatch via Kafka |

## Prerequisites

- Java 17+
- Docker & Docker Compose

## Quick Start

### 1. Start infrastructure

```bash
docker-compose up -d
```

### 2. Build all modules

```bash
.\mvnw.cmd clean install -DskipTests
```

### 3. Run services (separate terminals)

```bash
.\mvnw.cmd spring-boot:run -pl services/auth-service
.\mvnw.cmd spring-boot:run -pl services/user-service
.\mvnw.cmd spring-boot:run -pl services/driver-service
.\mvnw.cmd spring-boot:run -pl services/trip-service
.\mvnw.cmd spring-boot:run -pl services/location-service
.\mvnw.cmd spring-boot:run -pl services/matching-service
.\mvnw.cmd spring-boot:run -pl services/pricing-service
.\mvnw.cmd spring-boot:run -pl services/payment-service
.\mvnw.cmd spring-boot:run -pl services/notification-service
.\mvnw.cmd spring-boot:run -pl services/api-gateway
```

### 4. Full ride flow

```bash
# Register rider
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"rider@test.com","password":"pass123","role":"RIDER"}'

# Register driver
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"driver@test.com","password":"pass123","role":"DRIVER"}'

# Login (save the token)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"rider@test.com","password":"pass123"}'

# Driver goes online + sends location
curl -X POST "http://localhost:8080/api/locations/online?driverId=DRIVER_UUID" \
  -H "Authorization: Bearer TOKEN"

curl -X POST http://localhost:8080/api/locations \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"driverId":"DRIVER_UUID","latitude":12.9720,"longitude":77.5950}'

# Request a ride
curl -X POST http://localhost:8080/api/trips \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"riderId":"RIDER_UUID","pickupLat":12.9716,"pickupLng":77.5946,"dropoffLat":12.9352,"dropoffLng":77.6245}'

# Driver accepts → arrives → starts → completes
curl -X POST "http://localhost:8080/api/trips/TRIP_UUID/accept?driverId=DRIVER_UUID" \
  -H "Authorization: Bearer TOKEN"
```

## Trip Lifecycle

```
REQUESTED → MATCHED → ACCEPTED → ARRIVED → IN_PROGRESS → COMPLETED
                ↓         ↓          ↓           ↓
            CANCELLED  CANCELLED  CANCELLED  CANCELLED
```

## Kafka Topics

| Topic | Producer | Consumers |
|-------|----------|-----------|
| `ride.requested` | trip-service | matching-service |
| `driver.matched` | matching-service | trip-service, notification-service |
| `driver.location.updated` | location-service | — |
| `trip.state.changed` | trip-service | payment, notification, location |
| `payment.completed` | payment-service | notification-service |

## Tech Stack

- **Java 17** / **Spring Boot 3.2** / **Spring Cloud Gateway**
- **PostgreSQL** + **Flyway** — persistent storage
- **Redis** — driver geo-index (GEORADIUS)
- **Apache Kafka** — event-driven communication
- **JWT** — stateless authentication
- **Transactional Outbox** — reliable payment events
- **Resilience4j** — circuit breaker with fallback (trip → pricing)
- **Prometheus + Grafana** — metrics & dashboards (Micrometer)
- **OpenTelemetry + Jaeger** — distributed tracing across services
- **springdoc / OpenAPI 3** — auto-generated API docs, aggregated in a single Swagger UI at the gateway
- **Docker Compose** — local development
- **Testcontainers** — integration tests
- **GitHub Actions** — CI/CD
- **Kubernetes** — cluster deployment
- **React + Vite + TypeScript** — web frontend

---

## Frontend (web UI)

React + Vite app in `web/`, proxied to the API gateway:

```bash
cd web
npm install
npm run dev
```

Open http://localhost:5173 — with the backend stack running on `:8080`.

Flows: landing → register/login as rider or driver → request ride / go online → full trip lifecycle.

---

## Docker (full stack)

Start infrastructure + all 10 microservices in containers:

```bash
.\mvnw.cmd package -DskipTests
docker compose -f docker-compose.yml -f docker-compose.services.yml up -d --build
```

API Gateway: http://localhost:8080

Build a single service image:

```bash
docker build --build-arg SERVICE_MODULE=services/trip-service -t rideflow/trip-service .
```

See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) for details.

### Gateway E2E (against running stack)

```bash
.\scripts\e2e-gateway.ps1
```

---

## Observability (Prometheus + Grafana)

Every service exposes Micrometer metrics at `/actuator/prometheus`. The Docker stack
includes Prometheus (scrapes all 10 services every 10s) and Grafana with a
pre-provisioned dashboard.

```bash
docker compose -f docker-compose.yml -f docker-compose.services.yml up -d
```

- **Prometheus** → http://localhost:9090 (try `up{job="rideflow-services"}`)
- **Grafana** → http://localhost:3000 (admin / admin) → dashboard **RideFlow Platform Overview**

The dashboard tracks request throughput, p95 latency, 5xx error rate, JVM heap, and
CPU per service.

### Distributed Tracing (OpenTelemetry + Jaeger)

Every service is instrumented with **Micrometer Tracing** (OpenTelemetry bridge) and
exports spans via **OTLP** to **Jaeger**. Trace context (W3C `traceparent`) propagates
automatically across the gateway and inter-service HTTP calls, so a single request is
stitched into one end-to-end trace.

- **Jaeger UI** → http://localhost:16686

Example: a `POST /api/trips` request produces one trace spanning
**api-gateway → trip-service → pricing-service**:

![Jaeger distributed trace](docs/images/tracing-jaeger.png)

---

## API Documentation (Swagger / OpenAPI)

Every REST service ships an auto-generated **OpenAPI 3** spec (via **springdoc**), and the
**API Gateway aggregates all of them into a single Swagger UI**. Pick any service from the
top-right dropdown to explore and try its endpoints — no need to hop between ports.

- **Aggregated Swagger UI** → http://localhost:8080/swagger-ui.html
- Per-service raw spec through the gateway → `http://localhost:8080/api-docs/{service}`
  (e.g. `/api-docs/trip-service`)
- Each service also serves its own UI directly, e.g. trip-service →
  http://localhost:8081/swagger-ui.html

Swagger UI paths are whitelisted in the gateway's JWT filter, so docs are browsable without a token.

![Aggregated Swagger UI](docs/images/swagger-ui.png)

---

## Integration Tests

Requires Docker (Testcontainers). On Docker Desktop 29+, Testcontainers 1.21.4+ is required.

```bash
.\mvnw.cmd test -pl services/trip-service
```

Covers full trip lifecycle: REQUESTED → MATCHED → ACCEPTED → ARRIVED → IN_PROGRESS → COMPLETED, plus cancellation.

---

## CI/CD

GitHub Actions (`.github/workflows/ci.yml`):

1. **build-and-test** — `mvn clean verify` on push/PR
2. **docker-build** — builds all 10 service images after tests pass

---

## Kubernetes

Deploy to a local cluster (minikube, kind, or Docker Desktop Kubernetes):

```bash
# Build images into cluster (minikube example)
eval $(minikube docker-env)
for svc in auth-service trip-service api-gateway user-service driver-service location-service matching-service pricing-service payment-service notification-service; do
  docker build --build-arg SERVICE_MODULE=services/$svc -t rideflow/$svc:latest .
done

kubectl apply -k infra/k8s/
kubectl port-forward svc/api-gateway 8080:8080 -n rideflow
```

Manifests include all 10 microservices plus Postgres, Redis, and Kafka.

---

## License

MIT
