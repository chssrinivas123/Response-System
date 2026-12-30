# AI Integration Contract

Default base URL: `http://localhost:8000`.

Configure `app.ai.base-url` or `AI_BASE_URL`.
Optional bearer token: `AI_API_KEY`.

## POST /analyze

Request fields include `customer_id`, `first_name`, `last_name`, `tags`, `notes`, and `prompt`.

The response should contain:

- `model_name`
- `requirement_summary`
- `suggested_channel`
- `confidence_score`

## POST /generate

Request fields include `customer_id`, `first_name`, `last_name`, `tags`, and `prompt`.

The response should contain `content`.
