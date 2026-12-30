# Architecture

The backend follows Controller -> Service -> Repository -> Entity layering.

- Controllers validate HTTP DTOs and expose REST resources.
- Services implement transactions and business rules.
- Repositories provide JPA persistence.
- Mappers isolate entity/API conversion.
- Integration packages isolate the external FastAPI AI service and channel providers.
- Flyway owns database schema migrations.
- Scheduler processes communications whose scheduled time is due.
