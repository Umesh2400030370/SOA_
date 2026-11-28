import urllib.request
import urllib.error
import json
import time

def check_eureka():
    print("Checking Eureka registration...")
    req = urllib.request.Request("http://localhost:8761/eureka/apps", headers={"Accept": "application/json"})
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode())
        apps = data.get("applications", {}).get("application", [])
        registered = {}
        for app in apps:
            name = app.get("name")
            instances = app.get("instance", [])
            for inst in instances:
                status = inst.get("status")
                port = inst.get("port", {}).get("$")
                registered[name] = (status, port)
                print(f"Service: {name:<20} Status: {status:<8} Port: {port}")
        return registered

if __name__ == "__main__":
    check_eureka()
