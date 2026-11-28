# Notification Service

Centralized notification management service for the **Emergency Incident Response & Rescue Resource Allocation System**.

- **Port:** `8086`
- **Database:** `notification_db` (PostgreSQL)
- **Eureka Name:** `NOTIFICATION-SERVICE`
- **Gateway Path:** `/api/notifications/**`

---

## Architecture

```
incident-service ──┐
response-service ──┤──► NotificationClientHelper ──► POST /api/notifications (NOTIFICATION-SERVICE)
resource-service ──┘
```

All cross-service notification calls use the **fire-and-forget** pattern:
- Wrapped in `try-catch`
- Delivery failure is logged as a WARN and **never propagates** to the business transaction
- Compatible with the existing `AuditClientHelper` resilience pattern

---

## API Reference

All endpoints require a valid **JWT Bearer token**.

### POST `/api/notifications`
Create a notification. All authenticated roles can create notifications.

**Request Body:**
```json
{
  "recipient": "officialUser",
  "recipientRole": "EMERGENCY_OFFICIAL",
  "type": "INCIDENT_CREATED",
  "title": "New Incident Reported",
  "message": "Incident #42 reported at 5th Ave (Severity: HIGH, Priority: CRITICAL)",
  "priority": "HIGH",
  "relatedIncidentId": 42,
  "correlationId": "optional-correlation-id"
}
```

**Response:** `201 Created`

```json
{
  "id": 1,
  "recipient": "officialUser",
  "recipientRole": "EMERGENCY_OFFICIAL",
  "type": "INCIDENT_CREATED",
  "title": "New Incident Reported",
  "message": "...",
  "priority": "HIGH",
  "status": "SENT",
  "relatedIncidentId": 42,
  "createdAt": "2026-10-01T10:00:00",
  "sentAt": "2026-10-01T10:00:00",
  "correlationId": "optional-correlation-id"
}
```

---

### GET `/api/notifications`
Paginated list of notifications.

- **ADMIN / EMERGENCY_OFFICIAL**: can query by any `recipient` parameter
- **FIELD_RESPONDER**: restricted to own notifications only (recipient filter ignored)

**Query Parameters:**

| Parameter | Type | Description |
|-----------|------|-------------|
| `recipient` | string | Filter by recipient username (ADMIN/OFFICIAL only) |
| `type` | enum | `INCIDENT_CREATED`, `INCIDENT_STATUS_CHANGED`, `RESOURCE_ALLOCATED`, `RESPONSE_DISPATCHED`, `RESPONSE_COMPLETED`, `RESPONSE_CANCELLED`, `SYSTEM_ALERT` |
| `priority` | enum | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` |
| `status` | enum | `PENDING`, `SENT`, `READ`, `FAILED` |
| `relatedIncidentId` | long | Filter by incident ID |
| `relatedResponseId` | long | Filter by response ID |
| `from` | ISO datetime | Filter by `createdAt >= from` |
| `to` | ISO datetime | Filter by `createdAt <= to` |
| `page` | int | Page number (default: 0) |
| `size` | int | Page size (default: 20, max: 100) |
| `sortBy` | string | Sort field (default: `createdAt`) |
| `sortDirection` | string | `asc` or `desc` (default: `desc`) |

---

### GET `/api/notifications/{id}`
Get a single notification by ID.

- **ADMIN**: can access any notification
- Others: can only access their own (returns `403` otherwise)

**Response:** `200 OK` or `404 Not Found` or `403 Forbidden`

---

### PUT `/api/notifications/{id}/read`
Mark a notification as **READ**.

- **ADMIN**: can mark any notification
- Others: can only mark their own

**Valid transition:** `SENT → READ`

Returns `409 Conflict` if already in `READ` or `FAILED` state.

---

## Status Lifecycle

```
PENDING ──► SENT ──► READ (terminal)
        └──► FAILED (terminal)
```

---

## Notification Types

| Type | Triggered By | Event |
|------|-------------|-------|
| `INCIDENT_CREATED` | incident-service | New incident reported |
| `INCIDENT_STATUS_CHANGED` | incident-service | Status transition (REPORTED→VERIFIED→ACTIVE→RESOLVED→CLOSED) |
| `RESOURCE_ALLOCATED` | response-service / resource-service | Resource assigned to incident |
| `RESPONSE_DISPATCHED` | response-service | Response status → DISPATCHED |
| `RESPONSE_COMPLETED` | response-service | Response status → COMPLETED |
| `RESPONSE_CANCELLED` | response-service | Response status → CANCELLED |
| `SYSTEM_ALERT` | any service | Generic system-level alert |

---

## Priority Levels

| Priority | Usage |
|----------|-------|
| `CRITICAL` | Life-threatening severity events |
| `HIGH` | Incident creation, resource allocation, dispatch |
| `MEDIUM` | Status changes, completion events |
| `LOW` | Resource registration, closure events |

---

## Security

| Role | Create | List own | List all | Mark-as-read own | Mark-as-read any |
|------|--------|----------|----------|------------------|------------------|
| `ADMIN` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `EMERGENCY_OFFICIAL` | ✅ | ✅ | ✅* | ✅ | ❌ |
| `FIELD_RESPONDER` | ✅ | ✅ | ❌ | ✅ | ❌ |

> *EMERGENCY_OFFICIAL can filter by recipient but only in the list endpoint — the service returns a filtered list for non-ADMIN roles.

---

## Integration — Consumer Services

Each consuming microservice (incident-service, response-service, resource-service) includes:

- **`NotificationClient`** — OpenFeign interface targeting `NOTIFICATION-SERVICE`
- **`NotificationClientHelper`** — fire-and-forget helper with configurable default recipients
- **`CreateNotificationRequest`** — local DTO in `client.dto` package

### Configuration

Add to each consumer service's `application.properties`:

```properties
notification.default.admin-recipients=${NOTIFICATION_ADMIN_RECIPIENTS:admin}
notification.default.official-recipients=${NOTIFICATION_OFFICIAL_RECIPIENTS:emergency_official}
```

Override via environment variables in production to specify actual admin usernames.

---

## Database

| Table | Key Indexes |
|-------|-------------|
| `notifications` | `recipient`, `status`, `type`, `priority`, `created_at`, `related_incident_id`, `related_response_id` |

---

## Testing

The service includes:
- **`NotificationIntegrationTest`**: 15 MockMvc integration tests covering all RBAC, lifecycle, pagination, and error scenarios
- **`NotificationServiceTest`**: 16 unit tests covering validation, ownership, status transitions, and error cases

Run tests:
```bash
mvn clean test
```

---

## Running Locally

```bash
# Prerequisite: PostgreSQL with notification_db created
createdb notification_db

mvn spring-boot:run
```

Or with environment variables:
```bash
DB_PASSWORD=mypassword JWT_SECRET=mySecret mvn spring-boot:run
```

---

## API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8086/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8086/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8086/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8086/actuator/info` (Publicly accessible: name, description, version)
- **Metrics:** `http://localhost:8086/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
