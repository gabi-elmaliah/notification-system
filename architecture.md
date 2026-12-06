# Distributed Notification System — Architecture

## Purpose and scope
A centralized API allows multiple businesses to submit asynchronous email, SMS and push notifications, track status and receive webhook updates. One request may target multiple channels, each with independent processing and retry behavior. The system should support horizontal scaling and tolerate temporary infrastructure and provider failures.

## Technology stack
- Java 21, Spring Boot 4.2.0, Maven
- PostgreSQL 17, Spring Data JPA, Hibernate, Flyway
- Apache Kafka (planned)
- Docker Compose, Git/GitHub, VS Code with WSL/Ubuntu
- JUnit, Mockito, Testcontainers, CI/CD and Kubernetes are planned learning topics, not current capabilities.

## Current state
Spring Boot project, GitHub repository, PostgreSQL container and DBeaver connection have been set up. Spring Boot successfully connected to PostgreSQL. Flyway dependencies compiled successfully; migration execution has not yet been confirmed in the conversation. Business tables, API, Kafka, workers and webhooks are planned. Inspect the repository for the latest state.

## Code organization
Package by layer under `com.gabby.notification_system`: controller, service, repository, entity, dto, mapper, enums, config, producer, consumer, scheduler, exception. Create packages as required. The exact service deployment boundaries are not finalized; do not assume separate microservices already exist.

## Target flow
```mermaid
flowchart TD
    A[Business client] --> B[Notification API and authentication]
    B --> C[Notification service]
    C --> D[(PostgreSQL: notifications, channels, outbox)]
    D --> E[Outbox publisher]
    E --> F[Kafka]
    F --> G[Email worker]
    F --> H[SMS worker]
    F --> I[Push worker]
    G --> J[External providers]
    H --> J
    I --> J
    J --> K[Persist delivery result and webhook jobs]
    K --> L[(PostgreSQL)]
    L --> M[Webhook worker]
    M --> A
```

## Submission and authentication
Clients authenticate using API keys; derive client identity from authentication, never trust an arbitrary client ID in a request body. Validate recipient and channel-specific content. Require an idempotency key scoped to the client; a repeated identical request returns the existing notification, while conflicting reuse should be rejected. Persist the notification, channel rows and outbox events in one database transaction. Return HTTP 202 Accepted only after commit. The response contains a notification identifier; a status endpoint and webhooks are planned.

## Transactional outbox and Kafka
The API does not rely on a successful Kafka send to persist a notification. An outbox publisher reads committed pending events, publishes to Kafka and marks them published after acknowledgment. If Kafka is unavailable, events remain durable and can be retried. A crash after publishing but before marking the event may produce duplicates; consumers must be idempotent. Proposed topics: `notification.email`, `notification.sms`, `notification.push`. Topic naming, partitioning, retry implementation and publisher locking strategy are to be finalized. Use channel identity as a candidate message key; do not assume Kafka provides end-to-end exactly-once delivery.

## Workers and retries
Channel workers consume events, safely claim the corresponding delivery, call a provider, record attempts and update state. Retry transient errors using exponential backoff and jitter; permanently failed jobs should be tracked and routed to a DLQ where appropriate. Avoid holding database transactions open during network calls. Concurrent claims, lease recovery, offset commits and retry scheduling must be designed explicitly. Provider-side idempotency or reconciliation is required to address crashes/timeouts after a provider accepts a message; database deduplication alone cannot guarantee exactly-once external delivery.

## Status model
Proposed overall states: PENDING, PROCESSING, SENT, PARTIALLY_FAILED, FAILED. SENT initially means provider acceptance, not confirmed end-device delivery. All pending channels imply PENDING; unfinished work implies PROCESSING; all successful implies SENT; all permanently failed implies FAILED; a terminal mixture implies PARTIALLY_FAILED. Retryable failures are nonterminal. Aggregate updates must be concurrency-safe. Final channel state transitions are still to be agreed.

## Webhooks
Clients register endpoints and event subscriptions. Persist webhook delivery jobs atomically with relevant notification status changes. A separate worker delivers signed HTTP callbacks and retries independently. Webhook failure must never trigger a second notification send. Use stable event identifiers for receiver deduplication; require HTTPS and address SSRF risks before production use. Signing format, retry limits and event types remain to be finalized.

## Local infrastructure
PostgreSQL container `notification-postgres`, image `postgres:17`, local port 5432, database `notification_db`, user `notification_user`, named volume `postgres_data` mounted at `/var/lib/postgresql/data`. Spring Boot runs locally on port 8080; DBeaver is a separate database client. Development credentials belong in local configuration; production secrets must be managed securely. Flyway owns schema changes; Hibernate validates the schema. Kafka infrastructure is planned.
