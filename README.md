# RideFlow

Distributed ride-hailing platform built with Spring Boot microservices, Kafka, Redis, PostgreSQL, Docker, and Kubernetes.

## Architecture

```
Client → API Gateway (JWT) → Microservices
                                  ↓
                        Kafka + Redis + PostgreSQL
```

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
- **Docker Compose** — local development
- **Testcontainers** — integration tests
- **GitHub Actions** — CI/CD
- **Kubernetes** — cluster deployment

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
