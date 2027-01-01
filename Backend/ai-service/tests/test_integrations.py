import app.integrations
from app.integrations import ServiceClients
from app.settings import Settings


def test_service_clients_resolve_citizen_and_place_through_eureka(monkeypatch):
    calls = []

    def fake_do_service(**kwargs):
        calls.append(kwargs)
        return {"id": 42, "name": "Central Library"}

    monkeypatch.setattr(app.integrations.eureka_client, "do_service", fake_do_service)
    clients = ServiceClients(Settings(eureka_url="http://localhost:8761"))

    citizen = clients.get_citizen(42, "Bearer token")
    place = clients.get_mobility_place(7)

    assert citizen["id"] == 42
    assert place["name"] == "Central Library"
    assert calls == [
        {
            "app_name": "citizen-service",
            "service": "/api/citizens/42",
            "return_type": "json",
            "headers": {"Authorization": "Bearer token"},
            "timeout": 3.0,
        },
        {
            "app_name": "smart-places-service",
            "service": "/api/places/7",
            "return_type": "json",
            "headers": None,
            "timeout": 3.0,
        },
    ]
