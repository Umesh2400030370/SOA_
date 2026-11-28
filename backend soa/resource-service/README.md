# Resource Service

Emergency equipment and personnel resource management microservice for the Emergency Incident Response & Rescue Resource Allocation System.

- **Port:** `8083`
- **Database:** `resource_db` (PostgreSQL)
- **Eureka Name:** `RESOURCE-SERVICE`
- **Gateway Route:** `/api/resources/**`

---

## 1. Features
- Resource inventory tracking (`FIRE_TRUCK`, `AMBULANCE`, `POLICE`, `RESCUE_TEAM`, `MEDICAL_SUPPLIES`).
- Resource status tracking (`AVAILABLE`, `DISPATCHED`, `MAINTENANCE`, `OFFLINE`).
- OpenFeign communication with `AUDIT-SERVICE` and `NOTIFICATION-SERVICE`.
- Role-based authorization (`ADMIN`, `EMERGENCY_OFFICIAL`).

---

## 2. API Endpoints
- `POST /api/resources` - Register a new resource
- `GET /api/resources` - List all resources (optional filters by type, availability, location)
- `GET /api/resources/{id}` - Retrieve resource details
- `PUT /api/resources/{id}/availability` - Update availability state

---

## 3. API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8083/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8083/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8083/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8083/actuator/info` (Publicly accessible: name, description, version)
- **Circuit Breakers:** `http://localhost:8083/actuator/circuitbreakers` (Resilience4j circuit breaker state)
- **Metrics:** `http://localhost:8083/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
