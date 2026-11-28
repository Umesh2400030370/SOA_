# Incident Service

Incident lifecycle management microservice for the Emergency Incident Response & Rescue Resource Allocation System.

- **Port:** `8082`
- **Database:** `incident_db` (PostgreSQL)
- **Eureka Name:** `INCIDENT-SERVICE`
- **Gateway Route:** `/api/incidents/**`

---

## 1. Features
- Incident reporting, tracking, prioritization, and lifecycle status management.
- Audit event emission via OpenFeign (`AUDIT-SERVICE`).
- Notification event emission via OpenFeign (`NOTIFICATION-SERVICE`).
- Role-based authorization (`ADMIN`, `EMERGENCY_OFFICIAL`, `FIELD_RESPONDER`).

---

## 2. API Endpoints
- `POST /api/incidents` - Report a new incident
- `GET /api/incidents` - List all incidents
- `GET /api/incidents/{id}` - Retrieve incident by ID
- `PUT /api/incidents/{id}/status` - Update incident status
- `PUT /api/incidents/{id}/priority` - Update incident priority

---

## 3. API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8082/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8082/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8082/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8082/actuator/info` (Publicly accessible: name, description, version)
- **Circuit Breakers:** `http://localhost:8082/actuator/circuitbreakers` (Resilience4j circuit breaker state)
- **Metrics:** `http://localhost:8082/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
