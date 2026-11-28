# Auth Service

Authentication and User Identity Management microservice for the Emergency Incident Response & Rescue Resource Allocation System.

- **Port:** `8081`
- **Database:** `auth_db` (PostgreSQL)
- **Eureka Name:** `AUTH-SERVICE`
- **Gateway Route:** `/api/auth/**`

---

## 1. Features
- User registration and login with BCrypt password hashing.
- Role-based authorization (`ADMIN`, `EMERGENCY_OFFICIAL`, `FIELD_RESPONDER`).
- Stateless JWT issuance with HMAC-SHA signing (configurable expiration).
- Refresh token mechanism.

---

## 2. API Endpoints
- `POST /api/auth/register` - Register a new user
- `POST /api/auth/login` - Authenticate and obtain JWT
- `POST /api/auth/refresh` - Refresh access token

---

## 3. API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8081/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8081/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8081/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8081/actuator/info` (Publicly accessible: name, description, version)
- **Metrics:** `http://localhost:8081/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
