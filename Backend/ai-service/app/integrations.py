import logging

import httpx
import py_eureka_client.eureka_client as eureka_client
import py_eureka_client.http_client as eureka_http

from app.settings import Settings

logger = logging.getLogger(__name__)


class ServiceClients:
    def __init__(self, config: Settings):
        self._config = config

    def _get_json(
        self,
        base_url: str,
        service_name: str,
        path: str,
        headers: dict[str, str] | None = None,
    ) -> dict | None:
        if base_url:
            response = httpx.get(
                f"{base_url.rstrip('/')}{path}",
                headers=headers,
                timeout=3.0,
            )
            response.raise_for_status()
            return response.json()
        if not self._config.eureka_url:
            return None
        try:
            return eureka_client.do_service(
                app_name=service_name,
                service=path,
                return_type="json",
                headers=headers,
                timeout=3.0,
            )
        except (
            eureka_client.DiscoverException,
            eureka_client.EurekaServerConnectionException,
            eureka_client.WalkNodeException,
            eureka_http.HTTPError,
            eureka_http.URLError,
        ) as error:
            logger.warning("Service discovery call failed for %s%s: %s", service_name, path, error)
            return None

    def get_citizen(self, citizen_id: int, authorization: str | None) -> dict | None:
        if not self._config.ms1_base_url and not self._config.eureka_url:
            return None
        if not authorization:
            logger.warning("MS1 citizen lookup skipped: caller authorization was not supplied")
            return None
        try:
            return self._get_json(
                self._config.ms1_base_url,
                self._config.ms1_service_name,
                f"/api/citizens/{citizen_id}",
                headers={"Authorization": authorization},
            )
        except httpx.HTTPError as error:
            logger.warning("MS1 citizen lookup failed for citizen %s: %s", citizen_id, error)
            return None

    def get_mobility_place(self, place_id: int) -> dict | None:
        if not self._config.ms3_base_url and not self._config.eureka_url:
            return None
        try:
            return self._get_json(
                self._config.ms3_base_url,
                self._config.ms3_service_name,
                f"/api/places/{place_id}",
            )
        except httpx.HTTPError as error:
            logger.warning("MS3 place lookup failed for place %s: %s", place_id, error)
            return None
