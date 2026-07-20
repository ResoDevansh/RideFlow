# RideFlow Deployment Guide

## 1. Docker (local)

### Infrastructure only (dev with Maven)
```bash
docker compose up -d
.\mvnw.cmd spring-boot:run -pl services/trip-service
```

### Full stack in Docker
```bash
# Build JARs first (fast local path uses pre-built artifacts)
.\mvnw.cmd package -DskipTests

docker compose -f docker-compose.yml -f docker-compose.services.yml up -d --build
```

`docker-compose.services.yml` uses `Dockerfile.fast` (runtime-only, copies pre-built JARs). CI and reproducible builds still use the multi-stage `Dockerfile`.

API available at http://localhost:8080

### Build a single service image
```bash
docker build --build-arg SERVICE_MODULE=services/trip-service -t rideflow/trip-service .
```

---

## 2. Integration Tests

Requires Docker (Testcontainers). On **Docker Desktop 29+**, use Testcontainers **1.21.4+** (already configured in the parent POM). If tests fail on Windows with `BadRequestException Status 400`, ensure `services/trip-service/src/test/resources/docker-java.properties` contains `api.version=1.44`.

```bash
.\mvnw.cmd test -pl services/trip-service
```

Tests cover full trip lifecycle: REQUESTED → MATCHED → ACCEPTED → ARRIVED → IN_PROGRESS → COMPLETED

### Gateway E2E (running Docker or K8s stack)

```bash
.\scripts\e2e-gateway.ps1
.\scripts\e2e-gateway.ps1 -BaseUrl http://localhost:18080
```

---

## 3. CI/CD

GitHub Actions workflow (`.github/workflows/ci.yml`):
- **build-and-test**: `mvn clean verify` on every push/PR
- **docker-build**: builds all 10 service images after tests pass

---

## 4. Kubernetes (local cluster)

### Prerequisites
- kubectl
- minikube, kind, or Docker Desktop Kubernetes

### Build images into local cluster (minikube example)
```bash
eval $(minikube docker-env)
for svc in auth-service trip-service api-gateway user-service driver-service location-service matching-service pricing-service payment-service notification-service; do
  docker build --build-arg SERVICE_MODULE=services/$svc -t rideflow/$svc:latest .
done
```

### Deploy
```bash
# kind example (after images are loaded)
kind create cluster --name rideflow
for svc in auth-service trip-service api-gateway user-service driver-service location-service matching-service pricing-service payment-service notification-service; do
  kind load docker-image rideflow/$svc:latest --name rideflow
done

kubectl apply -k infra/k8s/
kubectl port-forward svc/api-gateway 18080:8080 -n rideflow
# then: .\scripts\e2e-gateway.ps1 -BaseUrl http://localhost:18080
```

> **Note:** Kafka Deployment sets `enableServiceLinks: false` so Kubernetes does not inject a `KAFKA_PORT` env var that breaks the Confluent image.

---

## Service Ports Reference

| Service | Port |
|---------|------|
| api-gateway | 8080 |
| trip-service | 8081 |
| location-service | 8082 |
| matching-service | 8083 |
| auth-service | 8084 |
| user-service | 8085 |
| driver-service | 8086 |
| pricing-service | 8087 |
| payment-service | 8088 |
| notification-service | 8089 |
