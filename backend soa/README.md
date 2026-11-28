# Emergency Incident Response & Rescue Resource Allocation System

Backend Microservices Security & Environment Configuration Guide.

## Environment Variables

To protect sensitive credentials and prevent secrets from being exposed in source code or configuration files, all credentials and secrets are configured via environment variables.

| Environment Variable | Description | Default (Local Dev) | Mandatory in Production |
|----------------------|-------------|---------------------|--------------------------|
| `DB_USERNAME` | PostgreSQL database user | `postgres` | Recommended |
| `DB_PASSWORD` | PostgreSQL database password | *(empty)* | **Yes** |
| `JWT_SECRET` | Secret key (HMAC-SHA, min 256 bits / 32 bytes) used for signing and validating JWTs | *(none, enforced at runtime)* | **Yes** |
| `DB_HOST` | PostgreSQL database host | `localhost` | No |
| `DB_PORT` | PostgreSQL database port | `5433` | No |
| `DB_URL` | Complete JDBC URL override (if specified, overrides host/port/db) | *(constructed from host/port/db)* | No |
| `EUREKA_SERVER_URL` | Service discovery registry endpoint | `http://localhost:8761/eureka/` | No |
| `JWT_EXPIRATION_MS` | JWT token validity in milliseconds | `86400000` (24h) | No |

> **Important**: The `JWT_SECRET` configured in `auth-service` (which issues tokens) and `api-gateway` (which validates incoming tokens on protected routes) **must be identical**.

---

## Starting the System Locally

### 1. Set Environment Variables

#### In PowerShell (Windows):
```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your_postgres_password"
$env:JWT_SECRET  = "your-secure-256-bit-jwt-secret-string-at-least-32-bytes"
```

#### In Bash (Linux / macOS):
```bash
export DB_USERNAME="postgres"
export DB_PASSWORD="your_postgres_password"
export JWT_SECRET="your-secure-256-bit-jwt-secret-string-at-least-32-bytes"
```

### 2. Build the Microservices
```bash
mvn clean test package
```

### 3. Start the Microservices (in order)
1. **Eureka Server** (Port `8761`)
   ```bash
   java -jar eureka-server/target/eureka-server-0.0.1-SNAPSHOT.jar
   ```
2. **Auth Service** (Port `8081`)
   ```bash
   java -jar auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
   ```
3. **Incident Service** (Port `8082`)
   ```bash
   java -jar incident-service/target/incident-service-0.0.1-SNAPSHOT.jar
   ```
4. **Resource Service** (Port `8083`)
   ```bash
   java -jar resource-service/target/resource-service-0.0.1-SNAPSHOT.jar
   ```
5. **Response Service** (Port `8084`)
   ```bash
   java -jar response-service/target/response-service-0.0.1-SNAPSHOT.jar
   ```
6. **Audit Service** (Port `8085`)
   ```bash
   java -jar audit-service/target/audit-service-0.0.1-SNAPSHOT.jar
   ```
7. **Notification Service** (Port `8086`)
   ```bash
   java -jar notification-service/target/notification-service-0.0.1-SNAPSHOT.jar
   ```
8. **API Gateway** (Port `8090`)
   ```bash
   java -jar api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar
   ```

### 4. Service Architecture & Endpoints Table

| Service | Port | Swagger UI | OpenAPI Docs | Health Endpoint |
|---|---|---|---|---|
| **api-gateway** | 8090 | N/A (Reactive Gateway) | N/A | `http://localhost:8090/actuator/health` |
| **auth-service** | 8081 | `http://localhost:8081/swagger-ui/index.html` | `http://localhost:8081/v3/api-docs` | `http://localhost:8081/actuator/health` |
| **incident-service** | 8082 | `http://localhost:8082/swagger-ui/index.html` | `http://localhost:8082/v3/api-docs` | `http://localhost:8082/actuator/health` |
| **resource-service** | 8083 | `http://localhost:8083/swagger-ui/index.html` | `http://localhost:8083/v3/api-docs` | `http://localhost:8083/actuator/health` |
| **response-service** | 8084 | `http://localhost:8084/swagger-ui/index.html` | `http://localhost:8084/v3/api-docs` | `http://localhost:8084/actuator/health` |
| **audit-service** | 8085 | `http://localhost:8085/swagger-ui/index.html` | `http://localhost:8085/v3/api-docs` | `http://localhost:8085/actuator/health` |
| **notification-service** | 8086 | `http://localhost:8086/swagger-ui/index.html` | `http://localhost:8086/v3/api-docs` | `http://localhost:8086/actuator/health` |
| **eureka-server** | 8761 | N/A (Eureka Dashboard) | N/A | `http://localhost:8761` |

### 5. Verification & Health Monitoring
- Eureka Dashboard: [http://localhost:8761](http://localhost:8761)
- API Gateway: [http://localhost:8090](http://localhost:8090)
- Actuator Health & Observability:
  - `GET /actuator/health` (Liveness & Readiness probes enabled)
  - `GET /actuator/info` (Application name, description, version)
  - `GET /actuator/metrics` (JVM, HTTP, system metrics — requires authentication)
  - `GET /actuator/circuitbreakers` (Response service Resilience4j circuit breaker state)
  - `GET /actuator/retries` (Resilience4j retry metrics)
  - `GET /actuator/bulkheads` (Resilience4j bulkhead concurrency)
