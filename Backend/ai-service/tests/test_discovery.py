import asyncio

import app.discovery
from app.discovery import EurekaRegistration
from app.settings import Settings


def test_registration_is_skipped_when_eureka_is_not_configured(monkeypatch):
    async def unexpected_client(**_):
        raise AssertionError("Eureka client should not be constructed")

    monkeypatch.setattr(app.discovery.eureka_client, "init_async", unexpected_client)
    registration = EurekaRegistration(Settings())

    asyncio.run(registration.start())


def test_registration_starts_and_stops_with_health_url(monkeypatch):
    calls = []

    async def fake_init(**kwargs):
        calls.append(("init", kwargs))

    async def fake_stop():
        calls.append(("stop", None))

    monkeypatch.setattr(app.discovery.eureka_client, "init_async", fake_init)
    monkeypatch.setattr(app.discovery.eureka_client, "stop_async", fake_stop)
    config = Settings(
        eureka_url="http://localhost:8761",
        eureka_app_name="relink-service",
        eureka_instance_host="127.0.0.1",
        eureka_instance_port=8090,
    )
    registration = EurekaRegistration(config)

    asyncio.run(registration.start())
    asyncio.run(registration.stop())

    assert calls == [
        (
            "init",
            {
                "eureka_server": "http://localhost:8761",
                "app_name": "relink-service",
                "instance_host": "127.0.0.1",
                "instance_port": 8090,
                "health_check_url": "http://127.0.0.1:8090/health",
            },
        ),
        ("stop", None),
    ]
