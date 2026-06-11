# Event Management API

Java backend REST API for event registration and check-in management. The project is intentionally professional but still beginner-friendly: requests enter a JAX-RS resource, business rules live in services, SQL is isolated in JDBC repositories, and responses are JSON.

## Stack

- Java 11+
- Jersey / JAX-RS
- Apache Tomcat 9
- JDBC
- MySQL
- Maven
- JSON request/response bodies
- No ORM

## Architecture

```text
Resource -> Service interface -> Service implementation -> Repository interface -> JDBC implementation -> MySQL
```

Packages:

```text
config       JAX-RS, Jackson, database connection config
model        Entity models and status enums
dto          Request/response DTOs
resource     REST endpoints
service      Business logic, validation, transactions
repository   JDBC SQL access
exception    JSON error handling
```

## Main Business Modules

- Event categories
- Events
- Participants
- Event registrations
- Check-in flow
- Registration summary reports

## Database Setup

Default connection:

```text
DB_URL=jdbc:mysql://localhost:3306/event_management?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
DB_USERNAME=root
DB_PASSWORD=
```

You can override these with environment variables or JVM system properties:

```text
-Devent.db.url=jdbc:mysql://localhost:3306/event_management?useSSL=false&serverTimezone=UTC
-Devent.db.username=root
-Devent.db.password=your_password
```

Create the database:

```sql
CREATE DATABASE event_management;
USE event_management;
```

Then run:

```text
src/main/resources/schema.sql
```

Optional sample data:

```text
src/main/resources/seed-data.sql
```

The schema includes primary keys, foreign keys, unique constraints, indexes, soft delete flags, and audit columns.
It also includes extension tables for registration status history and audit logs.

## Build

```bash
mvn clean package
```

WAR output:

```text
target/event-management-api.war
```

## Run Locally

With embedded Tomcat 9 through Maven Cargo:

```bash
mvn package cargo:run
```

The project is configured for port `8081`.

Health check:

```text
GET http://localhost:8081/event-management-api/api/events/health
```

Response:

```json
{
  "status": "API is running"
}
```

## Deploy to Tomcat

1. Install Apache Tomcat 9.
2. Build with `mvn clean package`.
3. Copy `target/event-management-api.war` to Tomcat `webapps`.
4. Start Tomcat.
5. Use:

```text
http://localhost:8080/event-management-api/api/events/health
```

Use Tomcat 9, not Tomcat 10, because this project uses `javax.ws.rs` and Servlet 4.

## Error Format

All handled errors return JSON:

```json
{
  "errorCode": "VALIDATION_ERROR",
  "message": "capacity must be greater than 0"
}
```

Common status codes:

- `400 Bad Request`: validation errors
- `404 Not Found`: missing entity
- `409 Conflict`: business conflict, duplicate registration, full event
- `500 Internal Server Error`: unexpected failure

## Status Values

Event status:

```text
ACTIVE
CANCELLED
COMPLETED
```

Registration status:

```text
REGISTERED
CANCELLED
ATTENDED
```

## Endpoints

### Event Categories CRUD

```text
GET    /api/event-categories
GET    /api/event-categories/{id}
POST   /api/event-categories
PUT    /api/event-categories/{id}
DELETE /api/event-categories/{id}
```

### Events CRUD

```text
GET    /api/events
GET    /api/events?status=ACTIVE
GET    /api/events?categoryId=1
GET    /api/events/{id}
POST   /api/events
PUT    /api/events/{id}
DELETE /api/events/{id}
```

### Participants CRUD

```text
GET    /api/participants
GET    /api/participants/{id}
POST   /api/participants
PUT    /api/participants/{id}
DELETE /api/participants/{id}
```

### Registrations CRUD

```text
GET    /api/registrations
GET    /api/registrations/{id}
POST   /api/registrations
PUT    /api/registrations/{id}
DELETE /api/registrations/{id}
```

### Business Endpoints

```text
POST /api/events/{id}/register
POST /api/events/{id}/register-bulk
POST /api/events/{id}/cancel-registration
POST /api/registrations/{id}/check-in
GET  /api/registrations/{id}/status-history
GET  /api/events/{id}/participants
GET  /api/events/{id}/participants/export
GET  /api/events/available
GET  /api/events/search?search=java&page=1&size=10
GET  /api/events/{id}/registration-summary
GET  /api/audit-logs
```

### Extensions Added

- Status history: `registration_status_history` stores old and new registration statuses.
- Pagination and search: `GET /api/events/search` supports `search`, `status`, `categoryId`, `page`, and `size`.
- Audit table: `audit_log` records registration actions such as register, bulk register, cancel, and check-in.
- CSV export: `GET /api/events/{id}/participants/export` returns participants as `text/csv`.
- Bulk operation: `POST /api/events/{id}/register-bulk` registers multiple participants in one transaction.

## Business Endpoint Design

Full endpoint-by-endpoint business design is documented in:

```text
BUSINESS_DESIGN.md
```

`POST /api/events/{id}/register`

Purpose: registers a participant for an active event if capacity is available.

Request:

```json
{
  "participantId": 1
}
```

Validation:

- Event must exist.
- Participant must exist.
- Event status must be `ACTIVE`.
- Event date must not be in the past.
- Participant must not already be registered.
- Capacity must not be full.

Processing:

- Opens a JDBC transaction.
- Reads event and participant.
- Checks existing registration and capacity.
- Inserts `event_registration`.
- Commits or rolls back.

Failure cases:

- `400` missing participantId
- `404` event or participant missing
- `409` duplicate registration or full event

`POST /api/registrations/{id}/check-in`

Purpose: marks a registered participant as attended.

Validation:

- Registration must exist.
- Cancelled registration cannot be checked in.
- Already attended registration returns conflict.

Processing:

- Opens a transaction.
- Reads registration.
- Updates status to `ATTENDED`.
- Commits or rolls back.

`GET /api/events/{id}/participants`

Purpose: lists participants registered for an event.

SQL concept: uses `JOIN` between `event_registration` and `participant`.

`GET /api/events/{id}/registration-summary`

Purpose: returns capacity, registered, attended, cancelled, and remaining seats.

SQL concept: uses `SUM(CASE ...)`, `GROUP BY`, and calculated remaining capacity.
The implementation also includes `COUNT` and `AVG` in this summary query.

Example response:

```json
{
  "eventId": 1,
  "eventTitle": "Java Backend Workshop",
  "capacity": 40,
  "totalRegistrations": 22,
  "registered": 12,
  "attended": 8,
  "cancelled": 2,
  "remaining": 28,
  "attendanceRate": 0.36
}
```

## Example Requests

Use:

```text
src/main/resources/api-examples.http
```

or import the same URLs manually in Postman or Charles.
