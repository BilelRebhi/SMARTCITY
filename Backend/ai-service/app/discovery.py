import logging

import py_eureka_client.eureka_client as eureka_client

from app.settings import Settings

logger = logging.getLogger(__name__)


class EurekaRegistration:
    def __init__(self, config: Settings):
        self._config = config
        self._started = False

    async def start(self) -> None:
        if not self._config.eureka_url:
            logger.info("Eureka registration is disabled")
            return

        await eureka_client.init_async(
            eureka_server=self._config.eureka_url,
            app_name=self._config.eureka_app_name,
            instance_host=self._config.eureka_instance_host,
            instance_port=self._config.eureka_instance_port,
            health_check_url=(
                f"http://{self._config.eureka_instance_host}:"
                f"{self._config.eureka_instance_port}/health"
            ),
        )
        self._started = True
        logger.info("Registered %s with Eureka", self._config.eureka_app_name)

    async def stop(self) -> None:
        if self._started:
            await eureka_client.stop_async()
            self._started = False
