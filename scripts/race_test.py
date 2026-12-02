import requests
from concurrent.futures import ThreadPoolExecutor
import os

BASE = os.environ.get("RACE_BASE_URL", "http://localhost:8080")
EMAIL = os.environ["RACE_EMAIL"]
PASSWORD = os.environ["RACE_PASSWORD"]
CAPACITY = 1
TOTAL_REQUESTS = 100

r = requests.post(f"{BASE}/api/auth/login", json={"email": EMAIL, "password": PASSWORD})
headers = {"Authorization": f"Bearer {r.json()['accessToken']}"}

event = requests.post(f"{BASE}/api/events", headers=headers, json={
    "title": "Race Test", "description": "concurrency test", "venue": "Test Hall",
    "startTime": "2027-06-01T18:00:00Z", "capacity": CAPACITY, "price": 100.00
}).json()
event_id = event["id"]

def book(_):
    return requests.post(f"{BASE}/api/bookings",
                         json={"eventId": event_id, "quantity": 1},
                         headers=headers).status_code

with ThreadPoolExecutor(max_workers=50) as pool:
    results = list(pool.map(book, range(TOTAL_REQUESTS)))

mine = requests.get(f"{BASE}/api/bookings", headers=headers).json()
sold = sum(b["quantity"] for b in mine
           if b["eventId"] == event_id and b["status"] == "CONFIRMED")

print("201s:", results.count(201), " 409s:", results.count(409), " other:",
      len(results) - results.count(201) - results.count(409))
print(f"Event {event_id}: capacity {CAPACITY}, tickets sold {sold}")
print("OVERBOOKED" if sold > CAPACITY else "OK")