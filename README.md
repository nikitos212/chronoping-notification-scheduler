# ChronoPing - Notification Scheduler & Delayed Task Backend

A production-style backend service for scheduling reminders and delayed notifications with persistent task execution.

`Java 17` `Spring Boot 3.5.x` `Gradle Kotlin DSL` `PostgreSQL` `Flyway` `Testcontainers`

## Overview

ChronoPing is a REST backend for:
- creating delayed notifications;
- processing due tasks reliably in batches;
- tracking delivery attempts;
- retrying failed deliveries with backoff;
- exposing status and operational metrics.

The service uses PostgreSQL as a source of truth and supports safe concurrent due-task polling via `FOR UPDATE SKIP LOCKED`.

## Tech Stack

- Java 17
- Spring Boot 3.5.x
- Spring Web
- Spring Data JPA
- Bean Validation (jakarta.validation)
- PostgreSQL
- Flyway
- Gradle (Kotlin DSL)
- Lombok
- JUnit 5, Mockito
- Testcontainers (PostgreSQL)
- Docker, Docker Compose

## Key Features

- Notification CRUD with soft delete.
- Status lifecycle management: `SCHEDULED`, `PROCESSING`, `SENT`, `FAILED`, `CANCELLED`.
- Manual due processing endpoint.
- Automatic scheduled processing (`@Scheduled`) with feature toggle.
- Retry mechanism with configurable max retries and backoff policy.
- Delivery attempt history in `notification_attempts`.
- Rescheduling for `FAILED` and `CANCELLED` notifications.
- Service stats endpoint.
- Structured JSON error responses via global exception handling.

## Architecture

```text
com.example.chronoping
├── config
├── controller
├── dto
│   ├── request
│   └── response
├── entity
├── enums
├── exception
├── mapper
├── repository
├── scheduler
├── service
│   ├── sender
│   └── impl
├── util
└── ChronoPingApplication.java
```

High-level flow:
1. Controller validates request DTOs.
2. Service layer executes business rules and state transitions.
3. Repository layer persists data and fetches due tasks with locking.
4. `NotificationSender` abstraction handles sending (logging implementation now).
5. `NotificationAttemptService` stores each send attempt.

## Notification Lifecycle

Success path:
`SCHEDULED -> PROCESSING -> SENT`

Failure with retry:
`SCHEDULED -> PROCESSING -> SCHEDULED`

Failure with exhausted retries:
`SCHEDULED -> PROCESSING -> FAILED`

Cancel:
`SCHEDULED -> CANCELLED`

Reschedule:
`FAILED -> SCHEDULED`
`CANCELLED -> SCHEDULED`

## Retry Policy

Implemented in `RetryPolicy`:
- Retry #1: +1 minute
- Retry #2: +5 minutes
- Retry #3: +15 minutes
- Retry #4 and beyond: +30 minutes

On failure:
- `retryCount` increments;
- `lastError` is stored;
- `nextAttemptAt` is recalculated;
- once `retryCount >= maxRetries`, status becomes `FAILED`.

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/notifications` | Create delayed notification |
| GET | `/api/v1/notifications` | List notifications with filters and pagination |
| GET | `/api/v1/notifications/{id}` | Get notification by id |
| PATCH | `/api/v1/notifications/{id}` | Update scheduled notification |
| DELETE | `/api/v1/notifications/{id}` | Soft delete notification |
| POST | `/api/v1/notifications/{id}/cancel` | Cancel scheduled notification |
| POST | `/api/v1/notifications/{id}/reschedule` | Reschedule failed or cancelled notification |
| GET | `/api/v1/notifications/{id}/attempts` | Get attempt history |
| POST | `/api/v1/notifications/process-due` | Manually process due tasks |
| GET | `/api/v1/notifications/stats` | Get service stats |
| GET | `/api/v1/health` | Health check |

## Request and Response Example

Create request:

```json
{
  "recipient": "user@example.com",
  "channel": "EMAIL",
  "subject": "Meeting reminder",
  "message": "Team sync starts in 10 minutes",
  "scheduledAt": "2027-01-01T10:00:00"
}
```

Success response:

```json
{
  "id": "uuid",
  "recipient": "user@example.com",
  "channel": "EMAIL",
  "subject": "Meeting reminder",
  "message": "Team sync starts in 10 minutes",
  "scheduledAt": "2027-01-01T10:00:00",
  "nextAttemptAt": "2027-01-01T10:00:00",
  "status": "SCHEDULED",
  "retryCount": 0,
  "maxRetries": 3,
  "createdAt": "...",
  "updatedAt": "..."
}
```

## Error Response Format

```json
{
  "timestamp": "2027-01-01T09:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "Notification not found",
  "path": "/api/v1/notifications/5d68..."
}
```

## Run Locally via Gradle

```bash
./gradlew clean build
./gradlew test
./gradlew bootRun
```

## Run with Docker Compose

```bash
docker compose up --build
```

Services:
- app: `http://localhost:8080`
- postgres: `localhost:5432` (`chronoping` / `chronoping`)

## Quick API Checks with curl

```bash
curl -X POST http://localhost:8080/api/v1/notifications \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "user@example.com",
    "channel": "EMAIL",
    "subject": "Meeting reminder",
    "message": "Team sync starts in 10 minutes",
    "scheduledAt": "2027-01-01T10:00:00"
  }'
```

```bash
curl -X POST http://localhost:8080/api/v1/notifications/process-due
```

```bash
curl http://localhost:8080/api/v1/notifications/stats
```

## Configuration

`application.yml` supports env overrides:
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `APP_SCHEDULER_ENABLED`
- `APP_SCHEDULER_FIXED_DELAY_MS`
- `APP_SCHEDULER_BATCH_SIZE`
- `APP_NOTIFICATION_DEFAULT_MAX_RETRIES`

## Database and Migrations

Flyway migration file:
- `src/main/resources/db/migration/V1__create_notifications_tables.sql`

Tables:
- `notifications`
- `notification_attempts`

Includes indexes for due-task scanning, status filtering, and attempt history queries.

## Testing

Unit tests cover:
- notification creation and validation logic;
- state constraints for update and cancel;
- retry and failed-state transitions;
- processing summary;
- stats aggregation;
- retry backoff policy.

Integration tests with Testcontainers cover:
- repository due-query behavior;
- processing flow with PostgreSQL.

Run tests:

```bash
./gradlew test
```

## Future Improvements

- Real senders (`EmailNotificationSender`, `TelegramNotificationSender`, `WebhookNotificationSender`).
- Idempotency keys for create API.
- Dead-letter queue integration.
- OpenAPI documentation.
- Distributed scheduler lock for multi-instance deployments.
- Micrometer metrics and dashboarding.
- Security layer (JWT or API key).

Built as a portfolio-ready backend project showcasing practical scheduling, reliability, and stateful task processing in Spring Boot.
