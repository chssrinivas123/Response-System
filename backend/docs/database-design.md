# Database Design

Core tables:

- `customers`: customer identity, contact details, consent, status and preferences.
- `campaigns`: campaign configuration and schedule.
- `communications`: outbound delivery state and provider identifiers.
- `import_jobs`: CSV/XLSX import metrics and failures.
- `ai_analysis`: AI analysis request/response and recommendation results.

Flyway migration: `src/main/resources/db/migration/V1__create_core_schema.sql`.
