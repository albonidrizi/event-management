# Event Management API Business Design

This file explains what each endpoint represents, who uses it, required data, validation, processing flow, response, and failure cases.

## Shared Rules

All endpoints return JSON. Validation errors return `400`, missing entities return `404`, business conflicts return `409`, and unexpected errors return `500`.

Error format:

```json
{
  "errorCode": "VALIDATION_ERROR",
  "message": "Title is required"
}
```

## Event Categories

### POST /api/event-categories

Purpose: create a category used to classify events.

Used by: admin users or seed/setup tools.

Request fields: `name`.

Validation: name is required and must be unique.

Processing: validate request, check duplicate category name, insert row.

Response: `201 Created` with the created category.

Failure cases: `400` missing name, `409` duplicate name.

### GET /api/event-categories

Purpose: list active categories.

Used by: admin UI, event creation forms, filters.

Request fields: none.

Validation: none.

Processing: select active categories ordered by name.

Response: `200 OK` with category list.

Failure cases: `500` unexpected database failure.

### GET /api/event-categories/{id}

Purpose: load one category.

Used by: admin edit screen or event detail enrichment.

Request fields: path `id`.

Validation: id must match an existing active category.

Processing: query category by id.

Response: `200 OK` with category details.

Failure cases: `404` category not found.

### PUT /api/event-categories/{id}

Purpose: update category name.

Used by: admin users.

Request fields: path `id`, body `name`.

Validation: category exists, name is required, name is unique.

Processing: validate, check duplicate, update row.

Response: `200 OK` with updated category.

Failure cases: `400` invalid request, `404` category not found, `409` duplicate name.

### DELETE /api/event-categories/{id}

Purpose: deactivate category.

Used by: admin users.

Request fields: path `id`.

Validation: category must exist.

Processing: check active event usage, then soft delete using `is_active = FALSE`.

Response: `204 No Content`.

Failure cases: `404` category not found, `409` category is in active use.

## Events

### POST /api/events

Purpose: create a new event.

Used by: admin users.

Request fields: `title`, `categoryId`, `eventDate`, `capacity`, optional `description`, optional `status`.

Validation: title required, category exists, event date is not in the past, capacity > 0, status is ACTIVE/CANCELLED/COMPLETED.

Processing: validate request, check category, insert event.

Response: `201 Created` with created event.

Failure cases: `400` invalid input or missing category.

### GET /api/events

Purpose: list/search events.

Used by: admin UI, public event list, Postman tests.

Request fields: optional query `status`, optional query `categoryId`.

Validation: status filter must be valid.

Processing: select active events, optionally filter by status/category, join category name.

Response: `200 OK` with event list.

Failure cases: `400` invalid filter.

### GET /api/events/{id}

Purpose: load one event.

Used by: event detail pages and admin edit forms.

Request fields: path `id`.

Validation: event must exist.

Processing: query event by id and join category name.

Response: `200 OK` with event details.

Failure cases: `404` event not found.

### PUT /api/events/{id}

Purpose: update event details.

Used by: admin users.

Request fields: path `id`, body event fields.

Validation: event exists, category exists, date not past, capacity > 0, valid status.

Processing: validate, update event, reload full response.

Response: `200 OK` with updated event.

Failure cases: `400` invalid input, `404` event not found.

### DELETE /api/events/{id}

Purpose: deactivate an event.

Used by: admin users.

Request fields: path `id`.

Validation: event exists and has no active registrations.

Processing: check active registrations, soft delete event.

Response: `204 No Content`.

Failure cases: `404` event not found, `409` event is in active use.

## Participants

### POST /api/participants

Purpose: create a participant.

Used by: registration forms, admin users.

Request fields: `fullName`, `email`, optional `phone`.

Validation: full name required, valid email required, email unique.

Processing: normalize email, check duplicate, insert participant.

Response: `201 Created` with participant.

Failure cases: `400` invalid fields, `409` duplicate email.

### GET /api/participants

Purpose: list active participants.

Used by: admin users.

Request fields: none.

Validation: none.

Processing: select active participants ordered by name.

Response: `200 OK` with participant list.

Failure cases: `500` unexpected database failure.

### GET /api/participants/{id}

Purpose: load one participant.

Used by: admin detail/edit screens.

Request fields: path `id`.

Validation: participant exists.

Processing: query participant by id.

Response: `200 OK` with participant.

Failure cases: `404` participant not found.

### PUT /api/participants/{id}

Purpose: update participant information.

Used by: admin users or profile management.

Request fields: path `id`, body `fullName`, `email`, optional `phone`.

Validation: participant exists, full name required, valid unique email.

Processing: validate, check duplicate email, update row.

Response: `200 OK` with updated participant.

Failure cases: `400` invalid fields, `404` participant not found, `409` duplicate email.

### DELETE /api/participants/{id}

Purpose: deactivate participant.

Used by: admin users.

Request fields: path `id`.

Validation: participant exists and has no active registrations.

Processing: check registration usage, soft delete participant.

Response: `204 No Content`.

Failure cases: `404` participant not found, `409` participant is in active use.

## Registrations

### POST /api/registrations

Purpose: create a registration directly.

Used by: admin users or integration scripts. Normal public flow should use `/api/events/{id}/register`.

Request fields: `eventId`, `participantId`, optional `status`.

Validation: event exists, participant exists, event active, no duplicate registration, capacity not full, valid status.

Processing: transaction opens, validates related rows, checks capacity, inserts registration, commits.

Response: `201 Created` with registration.

Failure cases: `400` invalid fields, `404` missing event/participant, `409` duplicate or full event.

### GET /api/registrations

Purpose: list registrations.

Used by: admin users and reports.

Request fields: none.

Validation: none.

Processing: join event and participant data.

Response: `200 OK` with registration list.

Failure cases: `500` unexpected database failure.

### GET /api/registrations/{id}

Purpose: load one registration.

Used by: admin users and check-in screens.

Request fields: path `id`.

Validation: registration exists.

Processing: join registration with event and participant.

Response: `200 OK` with registration.

Failure cases: `404` registration not found.

### PUT /api/registrations/{id}

Purpose: update registration details/status.

Used by: admin users.

Request fields: path `id`, body `eventId`, `participantId`, optional `status`.

Validation: registration exists, event exists, participant exists, valid status.

Processing: validate related rows, update registration.

Response: `200 OK` with updated registration.

Failure cases: `400` invalid fields, `404` missing registration/event/participant.

### DELETE /api/registrations/{id}

Purpose: remove a registration row.

Used by: admin cleanup. Business cancellation should use cancel endpoint.

Request fields: path `id`.

Validation: registration exists.

Processing: delete registration row.

Response: `204 No Content`.

Failure cases: `404` registration not found.

## Logical Endpoints

### POST /api/events/{id}/register

Purpose: register participant if event is active and capacity is not full.

Used by: public signup form, admin registration flow.

Request fields: path event `id`, body `participantId`.

Validation: event exists, participant exists, event active, event not past, no duplicate active registration, capacity available.

Processing: transaction opens, reads event/participant/registration count, inserts registration, commits.

Response: `200 OK` with registration.

Failure cases: `400` missing participantId, `404` missing event/participant, `409` duplicate/full/inactive/past event.

### POST /api/events/{id}/cancel-registration

Purpose: cancel participant registration.

Used by: admin users or participant cancellation flow.

Request fields: path event `id`, body `participantId`.

Validation: event exists, participant exists, registration exists, registration is not attended or already cancelled.

Processing: transaction opens, loads registration, updates status to CANCELLED, commits.

Response: `200 OK` with cancelled registration.

Failure cases: `400` missing participantId, `404` missing event/participant/registration, `409` invalid cancellation state.

### POST /api/registrations/{id}/check-in

Purpose: mark registered participant as attended.

Used by: event staff at entrance/check-in desk.

Request fields: path registration `id`.

Validation: registration exists, status is REGISTERED.

Processing: transaction opens, updates status to ATTENDED, commits.

Response: `200 OK` with updated registration.

Failure cases: `404` registration not found, `409` already attended or cancelled.

### GET /api/events/{id}/participants

Purpose: list registered/attended participants for event.

Used by: event staff, attendee list screens.

Request fields: path event `id`.

Validation: event exists.

Processing: JOIN `event_registration` with `participant`.

Response: `200 OK` with participants and registration status.

Failure cases: `404` event not found.

### GET /api/events/available

Purpose: list active events with remaining capacity.

Used by: public browse/search pages.

Request fields: none.

Validation: none.

Processing: JOIN category, LEFT JOIN registrations, COUNT registered participants, calculate remaining seats.

Response: `200 OK` with available events.

Failure cases: `500` unexpected database failure.

### GET /api/events/{id}/registration-summary

Purpose: aggregate capacity, registered, attended, cancelled, remaining.

Used by: admin dashboard and reports.

Request fields: path event `id`.

Validation: event exists.

Processing: LEFT JOIN registrations, COUNT total registrations, SUM status buckets, AVG attendance ratio, GROUP BY event.

Response: `200 OK` with summary.

Failure cases: `404` event not found.
