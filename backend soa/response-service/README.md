# Response Service - Automatic Emergency Resource Allocation & Dispatch

## Overview
The `response-service` coordinates emergency response and dispatch operations across the Incident and Resource services using REST and OpenFeign. It features an automatic allocation orchestration engine, controlled response lifecycle tracking, audit history, duplicate-assignment safeguards, and concurrency protection.

---

## Automatic Resource Allocation

### 1. Allocation Endpoint
- **URL:** `POST /api/responses/allocate/{incidentId}`
- **Security:** Requires JWT Bearer token with role `ADMIN` or `EMERGENCY_OFFICIAL`. `FIELD_RESPONDER` is rejected with `HTTP 403 Forbidden`. Unauthenticated requests receive `HTTP 401 Unauthorized`.
- **Optional Request Body:**
```json
{
  "preferredResourceType": "FIRE_TRUCK",
  "location": "Downtown"
}
```
- **Response (`201 Created`):**
```json
{
  "incidentId": 1001,
  "resourceId": 25,
  "resourceType": "FIRE_TRUCK",
  "location": "Downtown",
  "responseId": 5001,
  "responseStatus": "ASSIGNED",
  "message": "Resource allocated successfully"
}
```

---

### 2. Supported Resource Mappings
Deterministic mapping (`IncidentResourceMapper`) derives the required `ResourceType` based on incident characteristics:
- **Fire-related:** Keywords such as `fire`, `smoke`, `burn`, `blaze`, `flame`, `explosion`, `wildfire`, `gas leak` &rarr; `FIRE_TRUCK`
- **Rescue-related:** Keywords such as `rescue`, `trap`, `trapped`, `collapse`, `collapsed`, `drown`, `flood`, `earthquake` &rarr; `RESCUE_TEAM`
- **Police / Security-related:** Keywords such as `police`, `theft`, `robbery`, `crime`, `hostage`, `shooting`, `assault`, `riot`, `security`, `intruder`, `violence` &rarr; `POLICE`
- **Medical Supplies:** Keywords such as `supply`, `supplies`, `medicine`, `medication`, `blood`, `oxygen`, `equipment`, `vaccine`, `bandage` &rarr; `MEDICAL_SUPPLIES`
- **Medical / Casualty-related:** Keywords such as `medical`, `injury`, `injured`, `ambulance`, `cardiac`, `patient`, `casualty`, `hospital`, `heart`, `bleed`, `stroke`, `accident` &rarr; `AMBULANCE`
- **High/Critical Severity Fallback:** Defaults to `AMBULANCE`
- **Manual Override:** When `preferredResourceType` is provided in the request body, it overrides automatic mapping.

---

### 3. Resource Selection Algorithm
Deterministic selection (`DefaultResourceSelectionStrategy`):
1. **Availability:** Candidate must have `availability = AVAILABLE`.
2. **Matching Resource Type:** Candidate must match the required `ResourceType`.
3. **Exact Location Matching (Preference):** Resources whose location matches the incident (or requested) location are prioritized over non-matching locations.
4. **Oldest Available Resource:** Earliest `lastAvailableAt` (or `createdAt` if `lastAvailableAt` is null) is selected first.
5. **Deterministic Tie-Breaker:** Lowest numeric `resourceId` is chosen when all other criteria match.

> **Limitation Note:** This implementation performs **exact string location matching** rather than GPS/geographic coordinates or distance matrix routing.

---

### 4. Concurrency & Duplicate Protection
- **Incident Lock:** An in-memory mutex (`ConcurrentHashMap<Long, Object> incidentLocks`) prevents concurrent allocation requests from dispatching multiple resources for the same incident.
- **Resource Lock:** An in-memory mutex (`ConcurrentHashMap<Long, Object> resourceLocks`) prevents concurrent assignment of the same resource across different incidents.
- **Active Incident Check:** Verifies no active response (`ASSIGNED`, `DISPATCHED`, `IN_PROGRESS`) already exists for the incident; returns `HTTP 409 Conflict` if present.
- **Active Resource Check:** Database query `existsByResourceIdAndResponseStatusIn` guards against duplicate active resource assignments.

---

### 5. Failure & Compensation Behavior
- **Distributed Microservice REST Boundary:** REST calls across microservices do not participate in a distributed 2PC transaction.
- **Compensating Action:** If response creation fails after a resource has been marked `DISPATCHED`, the service executes a compensating call to revert the resource back to `AVAILABLE`.
- **Downstream Failure Handling:** If Incident Service or Resource Service is down or times out, the Feign exception is converted to `HTTP 503 Service Unavailable` with standard error response format.

---

### 6. Response History Audit
All automatic allocations write to the `response_history` table with reason `"AUTOMATIC_RESOURCE_ALLOCATION"` and record the authenticated username who triggered the allocation.

---

## 7. API Documentation & Observability (Part 19)

### Swagger / OpenAPI
- **Swagger UI:** `http://localhost:8084/swagger-ui/index.html`
- **OpenAPI 3.0 Spec:** `http://localhost:8084/v3/api-docs`
- **Authentication in Swagger:** Click **Authorize** button and supply `Bearer <JWT_TOKEN>`.

### Actuator Observability Endpoints
- **Health Check:** `http://localhost:8084/actuator/health` (Publicly accessible for liveness & readiness)
- **Application Info:** `http://localhost:8084/actuator/info` (Publicly accessible: name, description, version)
- **Circuit Breakers:** `http://localhost:8084/actuator/circuitbreakers` (Resilience4j circuit breaker state)
- **Retries:** `http://localhost:8084/actuator/retries` (Resilience4j retry metrics)
- **Bulkheads:** `http://localhost:8084/actuator/bulkheads` (Resilience4j bulkhead concurrency)
- **Metrics:** `http://localhost:8084/actuator/metrics` (Requires `ADMIN` or `EMERGENCY_OFFICIAL` authentication)
