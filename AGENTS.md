# AGENTS.md

## Project context
This is a multi-tenant distributed notification system and a learning-oriented backend portfolio project. The owner wants to understand each architectural and implementation decision.

## Required context
- Read `docs/architecture.md` before answering architecture questions or changing system behavior.
- Read `docs/database-design.md` before designing entities, repositories, SQL migrations or persistence logic.
- Treat these documents as the target design, not proof of implemented functionality. Inspect the actual code and configuration before making claims about implementation.
- If the code and documentation disagree, explain the discrepancy rather than silently choosing one.

## Working rules
- When asked a question, explain the concept without editing files unless explicitly requested.
- Explain the problem, proposed solution and relevant trade-offs before implementing a feature.
- Work incrementally; do not implement unrelated functionality or make major architectural decisions without approval.
- Follow package by layer: controller, service, repository, entity, dto, mapper, enums, config, producer, consumer, scheduler, exception. Create packages as needed.
- Keep HTTP handling in controllers, business logic in services and persistence in repositories. Separate API DTOs from JPA entities.
- Preserve asynchronous processing, transactional outbox, tenant isolation, independent channel and webhook delivery, and idempotency.
- Manage schema changes with Flyway; Hibernate should validate, not modify, the schema. Never silently edit applied migrations.
- Do not commit real secrets, raw API keys, provider credentials or webhook signing secrets.
- Update architecture/database documentation when an approved design change affects it. Do not create additional planning documents unless requested.

## Local commands
- Build: `./mvnw clean package`
- Test: `./mvnw test`
- Run: `./mvnw spring-boot:run`
- Infrastructure: `docker compose up -d`
- Use Java 21 and the Maven Wrapper. Do not claim tests or builds passed unless actually executed.
