import urllib.request
import urllib.error
import json
import time
import sys

BASE_URL = "http://localhost:8090"
EUREKA_URL = "http://localhost:8761/eureka/apps"

results = []

def record(test_name, passed, details=""):
    status = "PASS" if passed else "FAIL"
    results.append({"name": test_name, "status": status, "details": details})
    print(f"[{status}] {test_name}: {details}")

def http_req(endpoint, method="GET", data=None, token=None):
    url = f"{BASE_URL}{endpoint}"
    headers = {"Content-Type": "application/json", "Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    
    body = json.dumps(data).encode("utf-8") if data is not None else None
    req = urllib.request.Request(url, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req) as resp:
            resp_body = resp.read().decode("utf-8")
            parsed = json.loads(resp_body) if resp_body else {}
            return resp.status, parsed
    except urllib.error.HTTPError as e:
        err_body = e.read().decode("utf-8")
        try:
            parsed = json.loads(err_body)
        except Exception:
            parsed = {"raw": err_body}
        return e.code, parsed
    except Exception as e:
        return 0, {"error": str(e)}

def has_error_structure(body, expected_status=None):
    required = ["timestamp", "status", "error", "message", "path"]
    has_all = all(k in body for k in required)
    if expected_status:
        return has_all and body.get("status") == expected_status
    return has_all

def run_tests():
    print("=" * 60)
    print("STARTING COMPLETE SYSTEM RUNTIME & EXCEPTION VERIFICATION")
    print("=" * 60)

    # 0. Check Eureka UP status
    req = urllib.request.Request(EUREKA_URL, headers={"Accept": "application/json"})
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode())
        apps = data.get("applications", {}).get("application", [])
        registered = {app["name"]: app["instance"][0]["status"] for app in apps if "instance" in app and len(app["instance"]) > 0}
        
    expected_services = ["API-GATEWAY", "AUTH-SERVICE", "INCIDENT-SERVICE", "RESOURCE-SERVICE", "RESPONSE-SERVICE"]
    all_up = all(registered.get(s) == "UP" for s in expected_services)
    record("Verify Eureka Registration & UP status", all_up, f"Registered services: {registered}")

    ts = int(time.time())
    official_username = f"official_{ts}"
    password = "Password@123"

    # 1. Register an EMERGENCY_OFFICIAL
    status, body = http_req("/api/auth/register", method="POST", data={
        "username": official_username,
        "password": password,
        "role": "EMERGENCY_OFFICIAL"
    })
    reg_ok = (status == 201 and "token" in body and body.get("role") == "EMERGENCY_OFFICIAL")
    record("1. Register EMERGENCY_OFFICIAL", reg_ok, f"HTTP {status}, Response: {body.get('message')}")

    # 2. Login and capture JWT
    status, body = http_req("/api/auth/login", method="POST", data={
        "username": official_username,
        "password": password
    })
    token = body.get("token")
    login_ok = (status == 200 and token is not None)
    record("2. Login and capture JWT", login_ok, f"HTTP {status}, Token captured: {bool(token)}")

    # 3. Call protected API without JWT -> expect 401
    status, body = http_req("/api/incidents", method="GET", token=None)
    valid_err_401 = (status == 401 and has_error_structure(body, 401))
    record("3. Call protected API without JWT -> 401", valid_err_401, f"HTTP {status}, Error: {body}")

    # 4. Call same API with JWT -> expect success (200)
    status, body = http_req("/api/incidents", method="GET", token=token)
    record("4. Call protected API with JWT -> success", status == 200, f"HTTP {status}, Incident count: {len(body) if isinstance(body, list) else body}")

    # 5. Create an incident
    status, body = http_req("/api/incidents", method="POST", token=token, data={
        "location": "Sector 4 Industrial Area",
        "description": "Chemical spill with smoke emission",
        "severity": "CRITICAL",
        "status": "REPORTED"
    })
    incident_id = body.get("incidentId") or body.get("id")
    create_incident_ok = (status == 201 and incident_id is not None)
    record("5. Create incident", create_incident_ok, f"HTTP {status}, Incident ID: {incident_id}, Status: {body.get('status')}")

    # 6. Create an AVAILABLE resource
    status, body = http_req("/api/resources", method="POST", token=token, data={
        "type": "FIRE_TRUCK",
        "availability": "AVAILABLE",
        "location": "Station 2"
    })
    resource_id = body.get("resourceId") or body.get("id")
    create_resource_ok = (status == 201 and resource_id is not None and body.get("availability") == "AVAILABLE")
    record("6. Create AVAILABLE resource", create_resource_ok, f"HTTP {status}, Resource ID: {resource_id}, Availability: {body.get('availability')}")

    # 7. Create response using incidentId and resourceId
    status, body = http_req("/api/responses", method="POST", token=token, data={
        "incidentId": incident_id,
        "resourceId": resource_id
    })
    response_id = body.get("responseId") or body.get("id")
    create_response_ok = (status == 201 and response_id is not None and body.get("responseStatus") == "ASSIGNED")
    record("7. Create response using incidentId & resourceId", create_response_ok, f"HTTP {status}, Response ID: {response_id}, Status: {body.get('responseStatus')}")

    # 8. Verify Response Service -> Incident Service communication
    status, inc_body = http_req(f"/api/incidents/{incident_id}", method="GET", token=token)
    inc_ok = (status == 200 and (inc_body.get("incidentId") or inc_body.get("id")) == incident_id)
    record("8. Verify Response Service -> Incident Service communication", inc_ok, f"HTTP {status}, Verified incident exists: {inc_body.get('incidentId')}")

    # 9. Verify Response Service -> Resource Service communication
    status, res_body = http_req(f"/api/resources/{resource_id}", method="GET", token=token)
    res_comm_ok = (status == 200 and (res_body.get("resourceId") or res_body.get("id")) == resource_id)
    record("9. Verify Response Service -> Resource Service communication", res_comm_ok, f"HTTP {status}, Verified resource exists: {res_body.get('resourceId')}")

    # 10. Verify the resource becomes DISPATCHED upon response creation
    is_dispatched = (res_body.get("availability") == "DISPATCHED")
    record("10. Verify resource becomes DISPATCHED upon creation", is_dispatched, f"Resource #{resource_id} availability: {res_body.get('availability')}")

    # 11. Update response status to IN_PROGRESS and verify resource remains DISPATCHED
    status, body = http_req(f"/api/responses/{response_id}/status", method="PUT", token=token, data={
        "responseStatus": "IN_PROGRESS"
    })
    status_res_in_prog, res_in_prog = http_req(f"/api/resources/{resource_id}", method="GET", token=token)
    in_progress_ok = (status == 200 and body.get("responseStatus") == "IN_PROGRESS" and res_in_prog.get("availability") == "DISPATCHED")
    record("11. Update response status to IN_PROGRESS (keeps resource DISPATCHED)", in_progress_ok, 
           f"Response Status: {body.get('responseStatus')}, Resource Availability: {res_in_prog.get('availability')}")

    # 12. Update response status to COMPLETED and verify resource becomes AVAILABLE
    status, body = http_req(f"/api/responses/{response_id}/status", method="PUT", token=token, data={
        "responseStatus": "COMPLETED"
    })
    status_res_comp, res_comp = http_req(f"/api/resources/{resource_id}", method="GET", token=token)
    completed_ok = (status == 200 and body.get("responseStatus") == "COMPLETED" and res_comp.get("availability") == "AVAILABLE")
    record("12. Update response status to COMPLETED (transitions resource to AVAILABLE)", completed_ok, 
           f"Response Status: {body.get('responseStatus')}, Resource Availability: {res_comp.get('availability')}")

    # 13. Retrieve incident, resource, and response and verify final data
    status_inc, final_inc = http_req(f"/api/incidents/{incident_id}", method="GET", token=token)
    status_res, final_res = http_req(f"/api/resources/{resource_id}", method="GET", token=token)
    status_resp, final_resp = http_req(f"/api/responses/{response_id}", method="GET", token=token)
    final_data_ok = (
        status_inc == 200 and (final_inc.get("incidentId") or final_inc.get("id")) == incident_id and
        status_res == 200 and (final_res.get("resourceId") or final_res.get("id")) == resource_id and
        status_resp == 200 and (final_resp.get("responseId") or final_resp.get("id")) == response_id and
        final_resp.get("responseStatus") == "COMPLETED" and
        final_res.get("availability") == "AVAILABLE"
    )
    record("13. Retrieve incident, resource, response and verify final data", final_data_ok,
           f"Incident #{final_inc.get('incidentId')} (status: {final_inc.get('status')}), "
           f"Resource #{final_res.get('resourceId')} (availability: {final_res.get('availability')}), "
           f"Response #{final_resp.get('responseId')} (status: {final_resp.get('responseStatus')})")

    # =========================================================================
    # DETAILED EXCEPTION & STATUS CODE VERIFICATION
    # =========================================================================
    print("\n--- Exception Handling & Status Codes Verification ---")

    # E1. 400 BAD_REQUEST -> Empty username/password in register
    status, body = http_req("/api/auth/register", method="POST", data={"username": "", "password": ""})
    record("Exception 400: Invalid Request Data (blank credentials)", status == 400 and has_error_structure(body, 400),
           f"HTTP {status}, Body: {body}")

    # E2. 401 UNAUTHORIZED -> Invalid JWT
    status, body = http_req("/api/incidents", method="GET", token="invalid.jwt.token")
    record("Exception 401: Invalid JWT", status == 401 and has_error_structure(body, 401),
           f"HTTP {status}, Body: {body}")

    # E3. 401 UNAUTHORIZED -> Bad Login credentials
    status, body = http_req("/api/auth/login", method="POST", data={"username": official_username, "password": "WrongPassword"})
    record("Exception 401: Bad Login Credentials", status == 401 and has_error_structure(body, 401),
           f"HTTP {status}, Body: {body}")

    # E4. 403 FORBIDDEN -> Insufficient role (FIELD_RESPONDER trying to POST /api/resources)
    responder_username = f"responder_{ts}"
    http_req("/api/auth/register", method="POST", data={
        "username": responder_username,
        "password": password,
        "role": "FIELD_RESPONDER"
    })
    _, resp_login = http_req("/api/auth/login", method="POST", data={
        "username": responder_username,
        "password": password
    })
    responder_token = resp_login.get("token")
    status, body = http_req("/api/resources", method="POST", token=responder_token, data={
        "type": "AMBULANCE",
        "location": "Hospital A"
    })
    record("Exception 403: Insufficient Role (Access Denied)", status == 403 and has_error_structure(body, 403),
           f"HTTP {status}, Body: {body}")

    # E5. 404 NOT_FOUND -> Incident does not exist
    status, body = http_req("/api/incidents/999999", method="GET", token=token)
    record("Exception 404: Incident Not Found", status == 404 and has_error_structure(body, 404),
           f"HTTP {status}, Body: {body}")

    # E6. 404 NOT_FOUND -> Resource does not exist
    status, body = http_req("/api/resources/999999", method="GET", token=token)
    record("Exception 404: Resource Not Found", status == 404 and has_error_structure(body, 404),
           f"HTTP {status}, Body: {body}")

    # E7. 404 NOT_FOUND -> Response does not exist
    status, body = http_req("/api/responses/999999", method="GET", token=token)
    record("Exception 404: Response Not Found", status == 404 and has_error_structure(body, 404),
           f"HTTP {status}, Body: {body}")

    # E8. 404 NOT_FOUND -> Feign failure: invalid incident in response creation
    status, body = http_req("/api/responses", method="POST", token=token, data={
        "incidentId": 999999,
        "resourceId": resource_id
    })
    record("Exception 404: Downstream Entity Not Found (Feign Client)", status == 404 and has_error_structure(body, 404),
           f"HTTP {status}, Body: {body}")

    # E9. 409 CONFLICT -> Duplicate username in registration
    status, body = http_req("/api/auth/register", method="POST", data={
        "username": official_username,
        "password": password,
        "role": "EMERGENCY_OFFICIAL"
    })
    record("Exception 409: Duplicate Username Conflict", status == 409 and has_error_structure(body, 409),
           f"HTTP {status}, Body: {body}")

    # E10. 409 CONFLICT -> Conflicting resource state (assigning an unavailable/dispatched resource)
    # First assign resource to response
    status_assign, _ = http_req("/api/responses", method="POST", token=token, data={
        "incidentId": incident_id,
        "resourceId": resource_id
    })
    # Resource is now DISPATCHED. Try creating another response with the same resource:
    status_conflict, body_conflict = http_req("/api/responses", method="POST", token=token, data={
        "incidentId": incident_id,
        "resourceId": resource_id
    })
    record("Exception 409: Conflicting Resource State (Resource not AVAILABLE)", status_conflict == 409 and has_error_structure(body_conflict, 409),
           f"HTTP {status_conflict}, Body: {body_conflict}")

    print("\n" + "=" * 60)
    print("TEST SUMMARY")
    print("=" * 60)
    total = len(results)
    passed = sum(1 for r in results if r["status"] == "PASS")
    failed = total - passed
    for r in results:
        print(f"[{r['status']}] {r['name']}")
    print(f"\nTotal: {total} | Passed: {passed} | Failed: {failed}")

if __name__ == "__main__":
    run_tests()
