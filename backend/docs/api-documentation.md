# REST API

Use HTTP Basic authentication. JSON request and response payloads use ISO-8601 timestamps.

## Pagination

Customer list responses use Spring Data pageable parameters:
`page`, `size`, and `sort`.

## Customer import

Upload a `.csv` or `.xlsx` file to `POST /api/v1/customer-imports`.
Supported headers include `external_id`, `first_name`, `last_name`, `email`, `phone`,
`whatsapp_number`, `consent_given`, `tags`, and `notes`.

## Communication lifecycle

1. Schedule or queue a communication.
2. Send it immediately or let the scheduler process it.
3. Providers return success or failure provider information.
4. Use `/analytics` for status totals.
