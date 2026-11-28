# Audit Service

Centralized, immutable audit logging microservice for the Emergency Incident Response & Rescue Resource Allocation System.

---

## 1. Architecture

The **Audit Service** provides an append-only, tamper-proof repository of critical system events occurring across the emergency platform.

```
                           +-------------------+
                           |    API Gateway    |
                           |   (:8090/8085)    |
                           +---------+---------+
                                     |
               +---------------------+---------------------+
               | (JWT + X-Correlation-ID)                  |
               v                                           v
      +-----------------+                         +-----------------+
      | INCIDENT-SERVICE|                         | RESPONSE-SERVICE|
      +--------+--------+                         +--------+--------+
               |                                           |
               | OpenFeign (POST /api/audits)              | OpenFeign (POST /api/audits)
               +---------------------+---------------------+
                                     |
                                     v
                           +-------------------+
                           |   AUDIT-SERVICE   | (:8085)
                           +---------+---------+
                                     |
                                     v
                           +-------------------+
                           |     audit_db      | (PostgreSQL)
                           +-------------------+
```

- **Service Name:** `audit-service`
- **Port:** `8085`
- **Database:** `audit_db` (PostgreSQL)
- **Eureka Registration:** `AUDIT-SERVICE`
- **Protocol:** REST + OpenFeign

---

## 2. Database Schema

The `audit_logs` table is strictly **append-only**. No endpoints or operations allow updating or deleting records.

### Table: `audit_logs`

| Column | Type | Nullable | Description |
|---|---|---|---|
| `id` | BIGSERIAL | No | Primary Key |
| `timestamp` | TIMESTAMP | No | Event creation timestamp (UTC/ISO) |
| `username` | VARCHAR(255) | No | Authenticated user who performed the action |
| `user_role` | VARCHAR(255) | No | Role of the user (`ADMIN`, `EMERGENCY_OFFICIAL`, `FIELD_RESPONDER`) |
| `action` | VARCHAR(255) | No | Domain action identifier |
| `service_name` | VARCHAR(255) | No | Originating microservice |
| `entity_type` | VARCHAR(255) | No | Target entity domain (`INCIDENT`, `RESOURCE`, `RESPONSE`) |
| `entity_id` | VARCHAR(255) | No | Target entity primary key |
| `details` | TEXT | Yes | Contextual details, parameters, and metadata |
| `ip_address` | VARCHAR(255) | Yes | Caller IP address |
| `correlation_id`| VARCHAR(255) | Yes | Cross-service correlation identifier |

### Indexes

To optimize high-volume queries and filtering, the following indexes are maintained:
- `idx_audit_timestamp`: on `timestamp`
- `idx_audit_username`: on `username`
- `idx_audit_service_name`: on `service_name`
- `idx_audit_entity`: composite on `(entity_type, entity_id)`
- `idx_audit_action`: on `action`

---

## 3. APIs

### Endpoints

| Method | Endpoint | Allowed Roles | Description |
|---|---|---|---|
| `POST` | `/api/audits` | `ADMIN`, `EMERGENCY_OFFICIAL`, `FIELD_RESPONDER` | Append a new audit record (Returns `201 Created`) |
| `GET` | `/api/audits` | `ADMIN`, `EMERGENCY_OFFICIAL` | Query paginated, sorted, filtered audit history (Returns `200 OK`) |
| `GET` | `/api/audits/{id}` | `ADMIN`, `EMERGENCY_OFFICIAL` | Fetch a single audit record by ID (Returns `200 OK`) |

> **Note for `FIELD_RESPONDER`:**
> `FIELD_RESPONDER` is permitted to emit audit logs via `POST /api/audits`, but is strictly forbidden from querying audit logs via `GET /api/audits` or `GET /api/audits/{id}` (returns `403 Forbidden`).

---

## 4. Security Rules & Error Response

Consistent with all services, JWT Bearer tokens are validated on all requests.

- **Unauthenticated:** `401 Unauthorized`
- **Insufficient Role:** `403 Forbidden`
- **Resource Not Found:** `404 Not Found`
- **Validation Failure:** `400 Bad Request`

### Standardized Error Format

```json
{
  "timestamp": "2026-10-01T19:40:00",
  "status": 403,
  "error": "Forbidden",
  "message": "Access denied: insufficient permissions to view audit records",
  "path": "/api/audits"
}
```

---

## 5. Audit Actions

### Incident Service
- `INCIDENT_CREATED`: Triggered when an incident is initially reported.
- `INCIDENT_METADATA_UPDATED`: Triggered when location, severity, priority, or description is updated.
- `INCIDENT_STATUS_TRANSITION`: Triggered upon valid status change (e.g. `REPORTED` -> `VERIFIED`).
- `INCIDENT_CLOSED`: Triggered when an incident reaches `CLOSED` status.
- `INCIDENT_DELETED`: Triggered when an eligible incident is deleted.

### Resource Service
- `RESOURCE_CREATED`: Triggered when a new resource is added to the system.
- `RESOURCE_METADATA_UPDATED`: Triggered when type or location is modified.
- `AVAILABILITY_TRANSITION`: Triggered on status change (`AVAILABLE`, `DISPATCHED`, `MAINTENANCE`).
- `RESOURCE_DELETED`: Triggered when an eligible resource is deleted.

### Response Service
- `RESPONSE_CREATED`: Triggered when a response assignment is manually created.
- `AUTOMATIC_RESOURCE_ALLOCATION`: Triggered when the allocation engine selects and dispatches a resource.
- `RESPONSE_STATUS_CHANGED`: Triggered on lifecycle step (`ASSIGNED` -> `DISPATCHED` -> `IN_PROGRESS`).
- `RESPONSE_COMPLETED`: Triggered when response is marked `COMPLETED`.
- `RESPONSE_CANCELLED`: Triggered when response is marked `CANCELLED`.

---

## 6. Correlation ID Behavior

1. **API Gateway:** Inspects incoming `X-Correlation-ID`. If absent or blank, generates a `UUID`. It mutates the request header to propagate downstream and echoes it on the response.
2. **Feign Interceptor:** Downstream services forward `X-Correlation-ID` and `Authorization` headers on internal Feign calls.
3. **Audit Service:** Stores `correlationId` in `AuditLog`. If not explicitly supplied in the request body, resolves from the `X-Correlation-ID` header or generates a fallback `UUID`.

---

## 7. Reliability & Failure Isolation

Audit calls must **never** corrupt or fail the primary business transaction.
- Client services wrap OpenFeign calls inside `AuditClientHelper` in a `try-catch` block.
- Any network, timeout, or downstream `audit-service` downtime logs a warning and allows the business transaction to complete successfully.

---

## 8. Example Requests & Responses

### 1. Create Audit Record
`POST /api/audits`
**Header:** `Authorization: Bearer <TOKEN>`

**Request Body:**
```json
{
  "action": "AUTOMATIC_RESOURCE_ALLOCATION",
  "serviceName": "response-service",
  "entityType": "RESPONSE",
  "entityId": "42",
  "details": "incidentId=10, resourceId=5, responseId=42, status=ASSIGNED, resourceType=AMBULANCE"
}
```

**Response (`201 Created`):**
```json
{
  "id": 1,
  "timestamp": "2026-10-01T19:45:00",
  "username": "admin_user",
  "userRole": "ROLE_ADMIN",
  "action": "AUTOMATIC_RESOURCE_ALLOCATION",
  "serviceName": "response-service",
  "entityType": "RESPONSE",
  "entityId": "42",
  "details": "incidentId=10, resourceId=5, responseId=42, status=ASSIGNED, resourceType=AMBULANCE",
  "ipAddress": "127.0.0.1",
  "correlationId": "e1f13b18-bcf9-42b7-83eb-fbb9759d7b93"
}
```

### 2. Query Audit Records
`GET /api/audits?action=AUTOMATIC_RESOURCE_ALLOCATION&page=0&size=10&sortBy=timestamp&sortDirection=desc`
**Header:** `Authorization: Bearer <ADMIN_OR_OFFICIAL_TOKEN>`

**Response (`200 OK`):**
```json
{
  "content": [
    {
      "id": 1,
      "timestamp": "2026-10-01T19:45:00",
      "username": "admin_user",
      "userRole": "ROLE_ADMIN",
      "action": "AUTOMATIC_RESOURCE_ALLOCATION",
      "serviceName": "response-service",
      "entityType": "RESPONSE",
      "entityId": "42",
      "details": "incidentId=10, resourceId=5, responseId=42, status=ASSIGNED, resourceType=AMBULANCE",
      "ipAddress": "127.0.0.1",
      "correlationId": "e1f13b18-bcf9-42b7-83eb-fbb9759d7b93"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10
  },
  "totalElements": 1,
  "totalPages": 1
}
```

---

## 7. API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8085/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8085/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8085/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8085/actuator/info` (Publicly accessible: name, description, version)
- **Metrics:** `http://localhost:8085/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
