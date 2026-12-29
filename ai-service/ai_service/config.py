import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    service_api_key: str
    ai_base_url: str
    ai_api_key: str
    ai_model: str
    ai_timeout_seconds: float
    supported_languages: tuple[str, ...]

    @classmethod
    def from_env(cls) -> "Settings":
        languages = tuple(
            language.strip()
            for language in os.getenv("SUPPORTED_LANGUAGES", "English").split(",")
            if language.strip()
        )
        return cls(
            service_api_key=os.getenv("AI_SERVICE_API_KEY", ""),
            ai_base_url=os.getenv("AI_BASE_URL", ""),
            ai_api_key=os.getenv("AI_API_KEY", ""),
            ai_model=os.getenv("AI_MODEL", ""),
            ai_timeout_seconds=float(os.getenv("AI_TIMEOUT_SECONDS", "30")),
            supported_languages=languages or ("English",),
        )
