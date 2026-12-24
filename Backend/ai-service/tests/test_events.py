from unittest.mock import MagicMock

import pika

import app.events
from app.events import EventPublisher
from app.settings import Settings


def test_publisher_sends_durable_json_event(monkeypatch):
    config = Settings(rabbitmq_url="amqp://guest:guest@localhost:5672/%2F")
    connection = MagicMock()
    connection.is_open = True
    channel = connection.channel.return_value
    pika_connection = MagicMock(return_value=connection)
    publisher = EventPublisher(config)
    monkeypatch.setattr(app.events.pika, "BlockingConnection", pika_connection)
    published = publisher.publish("relink.match.suggested", {"match_id": "m-1"})

    assert published is True
    channel.exchange_declare.assert_called_once_with(
        exchange="relink.events",
        exchange_type="topic",
        durable=True,
    )
    channel.basic_publish.assert_called_once()
    assert connection.close.called


def test_publisher_reports_broker_unavailable_without_throwing(monkeypatch):
    config = Settings(rabbitmq_url="amqp://guest:guest@localhost:5672/%2F")
    publisher = EventPublisher(config)

    def fail_connection(_):
        raise pika.exceptions.AMQPConnectionError("broker unavailable")

    monkeypatch.setattr("app.events.pika.BlockingConnection", fail_connection)

    assert publisher.publish("relink.match.suggested", {"match_id": "m-1"}) is False
