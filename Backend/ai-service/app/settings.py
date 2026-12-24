from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    mongodb_uri: str = "mongodb://localhost:27017"
    mongodb_database: str = "relink_ai"
    ms1_base_url: str = ""
    ms3_base_url: str = ""
    rabbitmq_url: str = ""
    rabbitmq_exchange: str = "relink.events"

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")


settings = Settings()
