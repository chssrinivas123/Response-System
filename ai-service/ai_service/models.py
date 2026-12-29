from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator
from pydantic.alias_generators import to_camel


def clean_optional_text(value: object) -> object:
    if value is None:
        return None
    if not isinstance(value, str):
        raise ValueError("must be a string")
    cleaned = value.strip()
    return cleaned or None


def clean_required_text(value: object) -> object:
    if not isinstance(value, str):
        raise ValueError("must be a string")
    cleaned = " ".join(value.split())
    if not cleaned:
        raise ValueError("must not be empty")
    return cleaned


class APIModel(BaseModel):
    model_config = ConfigDict(
        extra="forbid",
        alias_generator=to_camel,
        populate_by_name=True,
    )


class ContactContext(APIModel):
    full_name: Annotated[str | None, Field(max_length=200)] = None
    attributes: dict[str, str | int | float | bool] = Field(default_factory=dict)

    @field_validator("full_name", mode="before")
    @classmethod
    def normalize_full_name(cls, value: object) -> object:
        return clean_optional_text(value)

    @field_validator("attributes", mode="before")
    @classmethod
    def normalize_attributes(cls, value: object) -> dict[str, str | int | float | bool]:
        if value is None:
            return {}
        if not isinstance(value, dict):
            raise ValueError("must be an object")

        cleaned: dict[str, str | int | float | bool] = {}
        for key, item in value.items():
            if not isinstance(key, str):
                raise ValueError("attribute names must be strings")
            name = key.strip()
            if not name or item is None:
                continue
            if isinstance(item, str):
                item = item.strip()
                if not item:
                    continue
            if isinstance(item, (str, int, float, bool)):
                cleaned[name] = item
                continue
            raise ValueError(f"attribute {name!r} must be a scalar value")
        return cleaned


class ConversationTurn(APIModel):
    role: Literal["customer", "agent"]
    content: Annotated[str, Field(min_length=1, max_length=2000)]

    @field_validator("content", mode="before")
    @classmethod
    def normalize_content(cls, value: object) -> object:
        return clean_required_text(value)


class AIRequest(APIModel):
    customer_id: Annotated[str, Field(min_length=1, max_length=100)]
    customer: ContactContext = Field(default_factory=ContactContext)
    conversation_history: Annotated[list[ConversationTurn], Field(max_length=50)] = Field(
        default_factory=list
    )
    latest_message: Annotated[str | None, Field(max_length=2000)] = None
    business_context: Annotated[str, Field(min_length=1, max_length=5000)]
    language: Annotated[str, Field(min_length=1, max_length=50)] = "English"

    @field_validator("customer_id", "business_context", "language", mode="before")
    @classmethod
    def normalize_required_fields(cls, value: object) -> object:
        return clean_required_text(value)

    @field_validator("latest_message", mode="before")
    @classmethod
    def normalize_latest_message(cls, value: object) -> object:
        return clean_optional_text(value)


Intent = Literal[
    "question",
    "interest",
    "objection",
    "not_interested",
    "opt_out",
    "request_callback",
    "greeting",
    "other",
    "unclear",
]


class ModelResult(APIModel):
    intent: Intent
    intent_confidence: Annotated[float, Field(ge=0, le=1)]
    customer_requirements: Annotated[list[str], Field(max_length=10)]
    context_summary: Annotated[str, Field(min_length=1, max_length=1000)]
    relevant_history: Annotated[list[str], Field(max_length=10)]
    personalized_message: Annotated[str, Field(min_length=1, max_length=2000)]
    spoken_response: Annotated[str, Field(min_length=1, max_length=1200)]
    language: Annotated[str, Field(min_length=1, max_length=50)]
    relevance_check_passed: bool
    grounding_check_passed: bool

    @field_validator(
        "customer_requirements",
        "relevant_history",
        mode="before",
    )
    @classmethod
    def normalize_lists(cls, values: object) -> object:
        if not isinstance(values, list):
            raise ValueError("must be a list")
        return [clean_required_text(value) for value in values]

    @field_validator(
        "context_summary",
        "personalized_message",
        "spoken_response",
        "language",
        mode="before",
    )
    @classmethod
    def normalize_text_fields(cls, value: object) -> object:
        return clean_required_text(value)


class ResponseValidation(APIModel):
    valid: Literal[True] = True
    relevance_check_passed: Literal[True] = True
    grounding_check_passed: Literal[True] = True
    structure_valid: Literal[True] = True
    language_matches: Literal[True] = True


class AIResponse(ModelResult):
    response_validation: ResponseValidation = Field(default_factory=ResponseValidation)
