# API Gateway

Central API Gateway and Reverse Proxy for the Emergency Incident Response & Rescue Resource Allocation System.

- **Port:** `8090`
- **Framework:** Spring Cloud Gateway (Reactive / WebFlux)
- **Eureka Name:** `API-GATEWAY`

---

## 1. Routing Table
- `/api/auth/**` -> `lb://AUTH-SERVICE`
- `/api/incidents/**` -> `lb://INCIDENT-SERVICE`
- `/api/resources/**` -> `lb://RESOURCE-SERVICE`
- `/api/responses/**` -> `lb://RESPONSE-SERVICE`
- `/api/audits/**` -> `lb://AUDIT-SERVICE`
- `/api/notifications/**` -> `lb://NOTIFICATION-SERVICE`

---

## 2. Security & Token Validation
- Reactive `JwtAuthenticationFilter` validates Bearer tokens on protected paths.
- Enforces role-based path permissions.
- Publicly permits `/api/auth/**` and `/actuator/**`.

---

## 3. Observability Endpoints (Part 19)
- **Health Check:** `http://localhost:8090/actuator/health`
- **Application Info:** `http://localhost:8090/actuator/info`
- **Gateway Route Information:** `http://localhost:8090/actuator/gateway/routes`
