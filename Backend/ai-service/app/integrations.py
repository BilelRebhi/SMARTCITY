import logging

import httpx

from app.settings import Settings

logger = logging.getLogger(__name__)


class ServiceClients:
    def __init__(self, config: Settings):
        self._config = config

    def get_citizen(self, citizen_id: int, authorization: str | None) -> dict | None:
        if not self._config.ms1_base_url:
            return None
        if not authorization:
            logger.warning("MS1 citizen lookup skipped: caller authorization was not supplied")
            return None
        try:
            response = httpx.get(
                f"{self._config.ms1_base_url.rstrip('/')}/api/citizens/{citizen_id}",
                headers={"Authorization": authorization},
                timeout=3.0,
            )
            response.raise_for_status()
            return response.json()
        except httpx.HTTPError as error:
            logger.warning("MS1 citizen lookup failed for citizen %s: %s", citizen_id, error)
            return None

    def get_mobility_place(self, place_id: int) -> dict | None:
        if not self._config.ms3_base_url:
            return None
        try:
            response = httpx.get(
                f"{self._config.ms3_base_url.rstrip('/')}/api/places/{place_id}",
                timeout=3.0,
            )
            response.raise_for_status()
            return response.json()
        except httpx.HTTPError as error:
            logger.warning("MS3 place lookup failed for place %s: %s", place_id, error)
            return None
