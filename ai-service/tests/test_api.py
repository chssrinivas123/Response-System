import asyncio
import json

import httpx
from fastapi.testclient import TestClient

from ai_service.config import Settings
from ai_service.generator import OpenAICompatibleGenerator
from ai_service.main import create_app
from ai_service.models import AIRequest, ModelResult


class FakeGenerator:
    def __init__(self, result: ModelResult) -> None:
        self.result = result
        self.received: AIRequest | None = None

    async def generate(self, request: AIRequest) -> ModelResult:
        self.received = request
        return self.result


def settings(**overrides: object) -> Settings:
    values: dict[str, object] = {
        "service_api_key": "test-key",
        "ai_base_url": "https://model.example/v1",
        "ai_api_key": "model-key",
        "ai_model": "test-model",
        "ai_timeout_seconds": 5,
        "supported_languages": ("English", "Hindi"),
    }
    values.update(overrides)
    return Settings(**values)  # type: ignore[arg-type]


def result(language: str = "English") -> ModelResult:
    return ModelResult(
        intent="question",
        intent_confidence=0.92,
        customer_requirements=["Course fees"],
        context_summary="The customer asked about course fees.",
        relevant_history=["Asked about available courses."],
        personalized_message="Sam, I can explain the course fees.",
        spoken_response="Sam, I can explain the course fees.",
        language=language,
        relevance_check_passed=True,
        grounding_check_passed=True,
    )


def test_health_is_public_and_response_requires_bearer_key() -> None:
    client = TestClient(create_app(settings(), FakeGenerator(result())))

    assert client.get("/health").json() == {"status": "ok"}
    response = client.post("/v1/respond", json={})

    assert response.status_code == 401


def test_cleans_customer_data_and_returns_structured_response() -> None:
    generator = FakeGenerator(result())
    client = TestClient(create_app(settings(), generator))
    response = client.post(
        "/v1/respond",
        headers={"Authorization": "Bearer test-key"},
        json={
            "customerId": "customer-7",
            "customer": {
                "fullName": "  Sam Example  ",
                "attributes": {
                    "  program ": "  Data Science ",
                    "empty": "   ",
                    "missing": None,
                    "year": 2027,
                },
            },
            "conversationHistory": [
                {"role": "customer", "content": "  Which courses are available?  "}
            ],
            "latestMessage": "  What are the fees? ",
            "businessContext": "College offers undergraduate courses.",
            "language": "english",
        },
    )

    assert response.status_code == 200
    assert generator.received is not None
    assert generator.received.customer.full_name == "Sam Example"
    assert generator.received.customer.attributes == {
        "program": "Data Science",
        "year": 2027,
    }
    assert generator.received.latest_message == "What are the fees?"
    assert generator.received.language == "English"
    assert response.json()["intent"] == "question"
    assert response.json()["responseValidation"] == {
        "valid": True,
        "relevanceCheckPassed": True,
        "groundingCheckPassed": True,
        "structureValid": True,
        "languageMatches": True,
    }


def test_rejects_unsupported_language_before_calling_model() -> None:
    generator = FakeGenerator(result())
    client = TestClient(create_app(settings(), generator))
    response = client.post(
        "/v1/respond",
        headers={"Authorization": "Bearer test-key"},
        json={
            "customerId": "customer-7",
            "businessContext": "College offers courses.",
            "language": "Tamil",
        },
    )

    assert response.status_code == 422
    assert generator.received is None


def test_rejects_model_output_in_the_wrong_language() -> None:
    client = TestClient(create_app(settings(), FakeGenerator(result("Hindi"))))
    response = client.post(
        "/v1/respond",
        headers={"Authorization": "Bearer test-key"},
        json={
            "customerId": "customer-7",
            "businessContext": "College offers courses.",
            "language": "English",
        },
    )

    assert response.status_code == 502


def test_rejects_malformed_customer_fields() -> None:
    client = TestClient(create_app(settings(), FakeGenerator(result())))
    response = client.post(
        "/v1/respond",
        headers={"Authorization": "Bearer test-key"},
        json={
            "customerId": "customer-7",
            "customer": {"attributes": {"nested": {"unsupported": True}}},
            "businessContext": "College offers courses.",
        },
    )

    assert response.status_code == 422


def test_rejects_model_output_that_fails_relevance_check() -> None:
    invalid_result = result().model_copy(update={"relevance_check_passed": False})
    client = TestClient(create_app(settings(), FakeGenerator(invalid_result)))
    response = client.post(
        "/v1/respond",
        headers={"Authorization": "Bearer test-key"},
        json={
            "customerId": "customer-7",
            "businessContext": "College offers courses.",
            "language": "English",
        },
    )

    assert response.status_code == 502


def test_openai_compatible_generator_uses_configured_endpoint_and_schema() -> None:
    def handle(request: httpx.Request) -> httpx.Response:
        assert request.url == "https://model.example/v1/chat/completions"
        assert request.headers["authorization"] == "Bearer model-key"
        payload = json.loads(request.content)
        assert payload["model"] == "test-model"
        assert payload["response_format"] == {"type": "json_object"}
        request_payload = json.loads(payload["messages"][1]["content"])
        assert request_payload["customerId"] == "customer-7"
        return httpx.Response(
            200,
            json={
                "choices": [
                    {"message": {"content": result().model_dump_json(by_alias=True)}}
                ]
            },
        )

    generator = OpenAICompatibleGenerator(
        settings(),
        transport=httpx.MockTransport(handle),
    )
    request = AIRequest(
        customer_id="customer-7",
        business_context="College offers courses.",
    )

    generated = asyncio.run(generator.generate(request))

    assert generated.intent == "question"
