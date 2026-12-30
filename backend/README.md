# AI Response Backend

Java 21 / Spring Boot backend for the AI-powered customer response system.

## Modules

- Customer CRUD and status filtering
- CSV/XLSX customer import
- AI requirement analysis and text generation integration
- Communication scheduling and delivery tracking
- Campaign execution for consented active customers
- Communication analytics
- Flyway MySQL migrations and Docker Compose

## Architecture

- Java 21 / Spring Boot 4 backend
- MySQL 8.4 for persistent customers, campaigns, consent history, communications and queue state
- Flyway migrations
- Dedicated mock/Supplier integration interfaces
- React/Vite frontend is external
- FastAPI AI service is external to this repository

## Prerequisites

- JDK 21
- Maven Wrapper
- Docker Desktop with Compose
- MySQL 8.4 for Compose deployments

## Environment setup

Copy `.env.example` to `.env` and replace placeholders. Never commit `.env`.

Important variables:

| Variable | Purpose |
|---|---|
| `DB_URL` | Optional datasource URL; Compose supplies `mysql:3306` automatically |
| `DB_NAME` | Database name; default `ai_response` |
| `DB_USERNAME` | Dedicated application database user |
| `DB_PASSWORD` | Application database password |
| `DB_ROOT_PASSWORD` | MySQL root password; never used by the backend |
| `DB_PORT` | Host MySQL port; default `3308` |
| `SECURITY_USERNAME` | HTTP Basic username |
| `SECURITY_PASSWORD` | HTTP Basic password |
| `AI_BASE_URL` | AI service URL; use `http://ai-service:8000` on a shared Docker network |
| `AI_API_KEY` | Bearer key for FastAPI |
| `AI_CONNECT_TIMEOUT_MS` | AI connection timeout |
| `AI_READ_TIMEOUT_MS` | AI read timeout |
| `QUEUE_MAX_ATTEMPTS` | Maximum outbound attempts |
| `QUEUE_RETRY_DELAY_MS` | Retry delay |
| `VOICE_PROVIDER`, `SMS_PROVIDER`, `WHATSAPP_PROVIDER` | Use `mock` until real credentials are configured |

## Database and Docker

The backend connects through the Compose service name `mysql:3306`. Host access is published on port `3308` by default.
The existing `mysql_data` volume is retained. Do not run `docker compose down -v`.

```powershell
copy .env.example .env
docker compose up --build -d
docker compose ps
docker compose logs mysql
docker compose logs backend
```

## Local startup

```powershell
copy .env.example .env
.\\mvnw.cmd spring-boot:run
```

The backend health endpoint is `http://localhost:8080/actuator/health`.
Maven writes generated build output to the local user Maven directory under
`.m2/ai-response-system/com.airesponse/ai-response-backend/target` to keep transient build files out of OneDrive-synced project folders.
The Dockerfile builds the application inside a Maven builder stage and does not rely on a pre-existing local `target` directory.

## AI contract

`POST /v1/respond`

```http
Authorization: Bearer <AI_SERVICE_API_KEY>
Content-Type: application/json
```

```json
{
  "customerId": 123,
  "customer": {
    "firstName": "Ada",
    "lastName": "Lovelace",
    "preferredChannel": "SMS",
    "language": "en"
  },
  "conversationHistory": [],
  "latestMessage": "I need help",
  "businessContext": "",
  "language": "en"
}
```

Expected fields: `intent`, `requirements`, `contextSummary`, `personalizedMessage`, `spokenResponse`.

The API key is sent only by the backend and must not be exposed to the frontend.

## Main API routes

- `GET|POST /api/v1/customers`
- `GET|PUT|DELETE /api/v1/customers/{id}`
- `POST /api/v1/customers/{id}/opt-out`
- `POST /api/v1/customer-imports`
- `GET|POST /api/v1/campaigns`
- `PUT /api/v1/campaigns/{id}`
- `POST /api/v1/campaigns/{id}/start`
- `POST /api/v1/campaigns/{id}/cancel`
- `POST /api/v1/communications`
- `POST /api/v1/communications/{id}/send`
- `POST /api/v1/communications/{id}/cancel`
- `POST /api/v1/communications/{id}/analyze`
- `POST /api/v1/communications/{id}/generate`
- `GET /api/v1/communications/analytics`

All API routes except actuator health/info use HTTP Basic authentication.

## Tests and package

```powershell
.\\mvnw.cmd clean test
.\\mvnw.cmd clean package
```

Running `mvn` with no explicit goal executes the `verify` lifecycle, including tests and packaging.

## Real provider configuration

Real voice/SMS/WhatsApp calls are deliberately not enabled until valid provider credentials and authorization exist.
Keep provider values on `mock` for local testing. When implementing a real provider, configure credentials only through environment variables,
validate webhook signatures, and preserve the same consent checks before sending.

## Current limitations

- The AI service is not assumed to be running; `/v1/respond` requires a reachable service.
- Voice, SMS and WhatsApp real-provider adapters are not configured and must not be represented as live integrations.
- Live speech-to-text and text-to-speech require the external provider/AI architecture to supply credentials and callbacks.

## Authentication

All API endpoints except Actuator health/info require HTTP Basic authentication.
Configure `SECURITY_USERNAME` and `SECURITY_PASSWORD` through environment variables.

## Main API routes

- `GET|POST /api/v1/customers`
- `GET|PUT|DELETE /api/v1/customers/{id}`
- `POST /api/v1/customer-imports`
- `GET /api/v1/customer-imports/{id}`
- `GET|POST /api/v1/campaigns`
- `POST /api/v1/campaigns/{id}/start`
- `POST /api/v1/communications`
- `POST /api/v1/communications/{id}/send`
- `POST /api/v1/communications/{id}/analyze`
- `POST /api/v1/communications/{id}/generate`
- `GET /api/v1/communications/analytics`

See `docs/` for architecture and integration contracts.
