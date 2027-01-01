from datetime import datetime, timezone

import mongomock
from fastapi.testclient import TestClient

from app.main import create_app


class FakePublisher:
    def __init__(self):
        self.events = []

    def publish(self, routing_key, payload):
        self.events.append((routing_key, payload))
        return True


class FakeServiceClients:
    def __init__(self):
        self.citizen_calls = []
        self.place_calls = []

    def get_citizen(self, citizen_id, authorization):
        self.citizen_calls.append((citizen_id, authorization))
        return {"id": citizen_id}

    def get_mobility_place(self, place_id):
        self.place_calls.append(place_id)
        return {"id": place_id, "name": "Central Library"}


def make_client():
    database = mongomock.MongoClient().relink_test
    publisher = FakePublisher()
    clients = FakeServiceClients()
    app = create_app(database=database, publisher=publisher, clients=clients)
    client = TestClient(app)
    client.__enter__()
    return client, database, publisher, clients


def report_payload(report_type, citizen_id, description, location="Central Library"):
    return {
        "citizen_id": citizen_id,
        "item_type": "BAGS",
        "description": description,
        "report_type": report_type,
        "location": location,
    }


def test_report_pair_creates_rule_match_notifications_and_event():
    client, database, publisher, _ = make_client()
    try:
        lost = client.post(
            "/api/reports",
            json=report_payload("LOST", 10, "Blue backpack with keychain"),
        )
        found = client.post(
            "/api/reports",
            json=report_payload("FOUND", 20, "Blue backpack found"),
        )

        assert lost.status_code == 201
        assert found.status_code == 201
        match = client.get("/api/matches", params={"report_id": lost.json()["id"]}).json()[0]
        assert match["status"] == "SUGGESTED"
        assert match["confidence_score"] >= 0.35
        assert database.notifications.count_documents({"type": "MATCH_FOUND"}) == 2
        assert publisher.events[0][0] == "relink.match.suggested"
    finally:
        client.__exit__(None, None, None)


def test_match_confirmation_and_completed_return_update_both_reports():
    client, database, publisher, _ = make_client()
    try:
        lost = client.post("/api/reports", json=report_payload("LOST", 10, "Blue backpack"))
        found = client.post("/api/reports", json=report_payload("FOUND", 20, "Blue backpack found"))
        match = client.get("/api/matches", params={"report_id": lost.json()["id"]}).json()[0]

        confirmed = client.patch(
            f"/api/matches/{match['id']}/status",
            json={"status": "CONFIRMED"},
        )
        scheduled = client.post(
            "/api/returns",
            json={
                "match_id": match["id"],
                "scheduled_date": "2026-12-30T12:00:00Z",
            },
        )
        completed = client.patch(
            f"/api/returns/{scheduled.json()['id']}/status",
            json={"status": "COMPLETED"},
        )

        assert confirmed.status_code == 200
        assert scheduled.status_code == 201
        assert completed.status_code == 200
        assert completed.json()["confirmed_at"] is not None
        assert database.item_reports.count_documents({"status": "RETURNED"}) == 2
        assert database.notifications.count_documents({"type": "RETURN_CONFIRMED"}) == 2
        assert publisher.events[-1][0] == "relink.return.confirmed"
        assert publisher.events[-1][1]["return_id"] == scheduled.json()["id"]
    finally:
        client.__exit__(None, None, None)


def test_reports_without_matching_description_and_place_do_not_create_match():
    client, database, _, _ = make_client()
    try:
        first = client.post(
            "/api/reports",
            json=report_payload("LOST", 10, "Blue backpack", "Park"),
        )
        second = client.post(
            "/api/reports",
            json=report_payload("FOUND", 20, "Silver wallet", "Station"),
        )

        assert first.status_code == 201
        assert second.status_code == 201
        assert database.matches.count_documents({}) == 0
    finally:
        client.__exit__(None, None, None)


def test_report_uses_mobility_place_name_when_location_is_omitted():
    client, _, _, clients = make_client()
    try:
        payload = report_payload("FOUND", 20, "Blue backpack")
        payload.pop("location")
        payload["mobility_place_id"] = 42

        response = client.post("/api/reports", json=payload)

        assert response.status_code == 201
        assert response.json()["location"] == "Central Library"
        assert clients.place_calls == [42]
    finally:
        client.__exit__(None, None, None)


def test_report_passes_authorization_to_synchronous_citizen_lookup():
    client, _, _, clients = make_client()
    try:
        response = client.post(
            "/api/reports",
            json=report_payload("LOST", 15, "Blue backpack"),
            headers={"Authorization": "Bearer test-token"},
        )

        assert response.status_code == 201
        assert clients.citizen_calls == [(15, "Bearer test-token")]
    finally:
        client.__exit__(None, None, None)


def test_notification_read_is_restricted_to_owning_citizen():
    client, database, _, _ = make_client()
    try:
        notification = {
            "_id": "notice-1",
            "citizen_id": 10,
            "type": "MATCH_FOUND",
            "message": "A possible match was found.",
            "reference_id": "match-1",
            "sent_at": datetime.now(timezone.utc),
            "status": "UNREAD",
        }
        database.notifications.insert_one(notification)

        forbidden = client.patch(
            "/api/notifications/notice-1/status",
            params={"citizen_id": 20},
            json={"status": "READ"},
        )
        marked = client.patch(
            "/api/notifications/notice-1/status",
            params={"citizen_id": 10},
            json={"status": "READ"},
        )

        assert forbidden.status_code == 404
        assert marked.status_code == 200
        assert marked.json()["status"] == "READ"
    finally:
        client.__exit__(None, None, None)
