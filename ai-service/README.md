# Customer Conversation AI

Standalone FastAPI service for the AI/model responsibilities. The Spring Boot
backend remains responsible for importing and storing customers, consent,
scheduling, calls, SMS, and WhatsApp. This service does not initiate or deliver
communications and does not persist customer information.

## What it does

- Validates and normalizes backend-supplied customer details and conversation history.
- Detects intent and extracts stated requirements.
- Summarizes relevant conversation history.
- Generates a personalized written reply and a concise, speech-friendly version.
- Checks the model's relevance/grounding assessment and validates output structure
  and requested response language. Relevance and grounding are model assessments,
  not an independent fact-check; the backend should apply its own business rules.
- Uses an OpenAI-compatible chat-completions endpoint, configurable for a compatible
  hosted API or local model gateway.

The model is instructed to use only supplied business/customer context and not
invent facts. Its output is advisory: the backend must enforce opt-outs and consent
and decide what actions to take.

## Run locally

Requires Python 3.10 or later.

```powershell
cd ai-service
py -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
Copy-Item .env.example .env
```

Set `AI_SERVICE_API_KEY`, `AI_BASE_URL`, `AI_API_KEY`, `AI_MODEL`, and
`SUPPORTED_LANGUAGES` in `.env`, then start the service:

```powershell
uvicorn ai_service.main:app --reload --env-file .env
```

`AI_BASE_URL` is the provider's OpenAI-compatible API base URL, such as a hosted
provider's `/v1` URL or an OpenAI-compatible local gateway. `AI_MODEL` must name
a model available at that endpoint. Never commit `.env` or send provider keys in
API request bodies. The default supported language is English; add agreed language
names as a comma-separated `SUPPORTED_LANGUAGES` value, for example
`English,Hindi,Tamil`. The configured model must support those languages.

The API key is a service-to-service credential for the Spring backend. `/health`
is public for health checks; `/v1/respond` requires
`Authorization: Bearer <AI_SERVICE_API_KEY>`.

## Request contract

`POST /v1/respond`

```json
{
  "customerId": "customer-123",
  "customer": {
    "fullName": "Sam Example",
    "attributes": {
      "program": "Data Science",
      "previous_interest": "Undergraduate courses"
    }
  },
  "conversationHistory": [
    { "role": "customer", "content": "I am looking at data courses." },
    { "role": "agent", "content": "I can share the available programs." }
  ],
  "latestMessage": "What are the fees?",
  "businessContext": "The college offers undergraduate courses. Fees are not provided.",
  "language": "English"
}
```

`customer` fields are optional; blank strings and empty attributes are removed.
`attributes` supports scalar string, number, and boolean values only. Include only
information needed for the response; do not send phone numbers, credentials, or
unnecessary sensitive data. `customerId` is accepted for backend correlation but
is omitted from the model-provider request. The service does not store or log
request contents.

Successful response:

```json
{
  "intent": "question",
  "intentConfidence": 0.92,
  "customerRequirements": ["Course fees"],
  "contextSummary": "The customer asked about course fees.",
  "relevantHistory": ["The customer is considering data courses."],
  "personalizedMessage": "Sam, I don't have the fee details here. Would you like the college team to share them?",
  "spokenResponse": "Sam, I don't have the fee details here. Would you like the college team to share them?",
  "language": "English",
  "relevanceCheckPassed": true,
  "groundingCheckPassed": true,
  "responseValidation": {
    "valid": true,
    "relevanceCheckPassed": true,
    "groundingCheckPassed": true,
    "structureValid": true,
    "languageMatches": true
  }
}
```

Intent values are `question`, `interest`, `objection`, `not_interested`,
`opt_out`, `request_callback`, `greeting`, `other`, and `unclear`. The Spring
backend should treat `opt_out` as a signal to apply its own suppression rules;
the AI service does not update consent or schedule follow-up.

Errors use standard HTTP statuses: `401` invalid service key, `422` invalid
request/unsupported language, `502` unavailable or invalid model response, and
`503` missing model/service configuration.

## Tests

```powershell
pytest
```

Tests use a fake model adapter and do not require provider credentials.
