import hmac
import logging
from http import HTTPStatus

from fastapi import Depends, FastAPI, Header, HTTPException, status

from ai_service.config import Settings
from ai_service.generator import (
    InvalidModelResponse,
    ModelNotConfigured,
    ModelUnavailable,
    OpenAICompatibleGenerator,
    ResponseGenerator,
)
from ai_service.models import AIRequest, AIResponse

logger = logging.getLogger("ai_service")


def create_app(
    settings: Settings | None = None,
    generator: ResponseGenerator | None = None,
) -> FastAPI:
    active_settings = settings or Settings.from_env()
    active_generator = generator or OpenAICompatibleGenerator(active_settings)
    app = FastAPI(
        title="Customer Conversation AI",
        version="1.0.0",
        description=(
            "Processes customer context and returns structured, speech-friendly "
            "responses. Communication delivery remains the backend's responsibility."
        ),
    )

    async def require_service_key(
        authorization: str | None = Header(default=None),
    ) -> None:
        if not active_settings.service_api_key:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="AI_SERVICE_API_KEY is not configured.",
            )
        expected = f"Bearer {active_settings.service_api_key}"
        if authorization is None or not hmac.compare_digest(authorization, expected):
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="A valid Bearer API key is required.",
                headers={"WWW-Authenticate": "Bearer"},
            )

    @app.get("/health")
    async def health() -> dict[str, str]:
        return {"status": "ok"}

    @app.post(
        "/v1/respond",
        response_model=AIResponse,
        dependencies=[Depends(require_service_key)],
    )
    async def respond(request: AIRequest) -> AIResponse:
        supported = {
            language.casefold(): language
            for language in active_settings.supported_languages
        }
        selected_language = supported.get(request.language.casefold())
        if selected_language is None:
            raise HTTPException(
                status_code=HTTPStatus.UNPROCESSABLE_ENTITY,
                detail={
                    "message": "language is not enabled for this service",
                    "supportedLanguages": list(active_settings.supported_languages),
                },
            )
        normalized_request = request.model_copy(
            update={"language": selected_language}
        )
        try:
            result = await active_generator.generate(normalized_request)
        except ModelNotConfigured as error:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="The AI model endpoint is not configured.",
            ) from error
        except ModelUnavailable as error:
            logger.warning("Configured AI model endpoint is unavailable.")
            raise HTTPException(
                status_code=status.HTTP_502_BAD_GATEWAY,
                detail="The AI model endpoint could not complete the request.",
            ) from error
        except InvalidModelResponse as error:
            logger.warning("Configured AI model returned an invalid response.")
            raise HTTPException(
                status_code=status.HTTP_502_BAD_GATEWAY,
                detail="The AI model returned a response that failed validation.",
            ) from error

        if result.language.casefold() != selected_language.casefold():
            logger.warning("Configured AI model returned an unexpected language.")
            raise HTTPException(
                status_code=status.HTTP_502_BAD_GATEWAY,
                detail="The AI model response language did not match the request.",
            )
        if not result.relevance_check_passed or not result.grounding_check_passed:
            logger.info("AI response failed its relevance or grounding check.")
            raise HTTPException(
                status_code=status.HTTP_502_BAD_GATEWAY,
                detail="The AI model response failed relevance or grounding checks.",
            )

        return AIResponse(**result.model_dump())

    return app


app = create_app()
