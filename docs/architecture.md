# RideFlow Architecture

## Overview

RideFlow is a full event-driven microservices platform for ride-hailing with 10 services communicating via Kafka, Redis, and PostgreSQL.

## Service Map

| Service | Port | Responsibility |
|---------|------|----------------|
| api-gateway | 8080 | JWT validation, routing |
| trip-service | 8081 | Trip state machine, audit events |
| location-service | 8082 | Redis GEO, driver online/offline |
| matching-service | 8083 | Nearest-driver matching |
| auth-service | 8084 | Register/login, JWT issuance |
| user-service | 8085 | Rider profiles |
| driver-service | 8086 | Driver profiles, vehicle info |
| pricing-service | 8087 | Fare estimation, surge pricing |
| payment-service | 8088 | Payment capture, transactional outbox |
| notification-service | 8089 | Push notification dispatch |

## Trip Lifecycle

```
REQUESTED → MATCHED → ACCEPTED → ARRIVED → IN_PROGRESS → COMPLETED
                ↓         ↓          ↓           ↓
            CANCELLED  CANCELLED  CANCELLED  CANCELLED
```

Each transition publishes `trip.state.changed` to Kafka.

## Event Flow (Complete Ride)

```
1. Rider registers → auth-service → JWT token
2. Rider creates profile → user-service
3. Driver registers → auth-service, creates profile → driver-service
4. Driver goes online → location-service (Redis)
5. Driver sends GPS → location-service (Redis GEO)
6. Rider requests ride → trip-service
   → calls pricing-service for fare estimate
   → saves trip (REQUESTED)
   → publishes ride.requested
7. matching-service finds nearest driver → publishes driver.matched
8. trip-service updates trip (MATCHED)
9. notification-service notifies driver
10. Driver accepts → ACCEPTED → ARRIVED → IN_PROGRESS → COMPLETED
11. On COMPLETED:
    → payment-service captures payment (transactional outbox)
    → publishes payment.completed
    → notification-service sends receipt
    → location-service sets driver back to AVAILABLE
```

## Kafka Topics

| Topic | Producer | Consumers |
|-------|----------|-----------|
| ride.requested | trip-service | matching-service |
| driver.matched | matching-service | trip-service, notification-service |
| driver.location.updated | location-service | — |
| trip.state.changed | trip-service | payment, notification, location |
| payment.completed | payment-service (via outbox) | notification-service |

## Data Stores

| Store | Services | Purpose |
|-------|----------|---------|
| PostgreSQL | auth, user, driver, trip, payment, notification | Persistent data |
| Redis | location, matching | Driver geo-index, availability |
| Kafka | all event-driven services | Async event bus |

## Key Patterns

- **State Machine** — trip-service validates transitions via allowed-state map
- **Transactional Outbox** — payment-service writes outbox row in same DB transaction, poller publishes to Kafka
- **JWT Gateway Filter** — api-gateway validates tokens, forwards X-User-Id/X-User-Role headers
- **Redis GEO** — sub-100ms nearby driver lookup via GEORADIUS
- **Surge Pricing** — time-based multiplier in pricing-service

## Future Enhancements

- Kubernetes deployment on AWS EKS
- OpenTelemetry distributed tracing
- WebSocket/SSE for real-time trip updates
- Stripe/Razorpay payment integration
- Dead letter queues for failed Kafka consumers

## Hardening (in progress)

- **Gateway RBAC** — JWT role checks for rider/driver routes
- **Resilience4j** — circuit breaker + local fare fallback on pricing calls
