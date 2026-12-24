import json
import logging
from typing import Any

import pika

from app.settings import Settings

logger = logging.getLogger(__name__)


class EventPublisher:
    def __init__(self, config: Settings):
        self._config = config

    def publish(self, routing_key: str, payload: dict[str, Any]) -> bool:
        if not self._config.rabbitmq_url:
            return False

        connection = None
        try:
            parameters = pika.URLParameters(self._config.rabbitmq_url)
            parameters.socket_timeout = 3
            parameters.blocked_connection_timeout = 3
            parameters.connection_attempts = 1
            connection = pika.BlockingConnection(parameters)
            channel = connection.channel()
            channel.exchange_declare(
                exchange=self._config.rabbitmq_exchange,
                exchange_type="topic",
                durable=True,
            )
            channel.basic_publish(
                exchange=self._config.rabbitmq_exchange,
                routing_key=routing_key,
                body=json.dumps(payload, default=str),
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                ),
            )
            return True
        except pika.exceptions.AMQPError as error:
            logger.warning("Could not publish %s event: %s", routing_key, error)
            return False
        finally:
            if connection is not None and connection.is_open:
                connection.close()
