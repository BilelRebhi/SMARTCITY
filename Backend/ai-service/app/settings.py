from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    mongodb_uri: str = "mongodb://localhost:27017"
    mongodb_database: str = "relink_ai"
    ms1_base_url: str = ""
    ms3_base_url: str = ""
    rabbitmq_url: str = ""
    rabbitmq_exchange: str = "relink.events"
    eureka_url: str = ""
    eureka_app_name: str = "relink-service"
    eureka_instance_host: str = "localhost"
    eureka_instance_port: int = 8090
    ms1_service_name: str = "citizen-service"
    ms3_service_name: str = "smart-places-service"

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")


settings = Settings()
