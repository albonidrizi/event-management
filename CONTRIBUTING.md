# Contributing

Thank you for helping improve Event Management API.

## Local Setup

1. Install Java 17+, Docker Desktop, and Git.
2. Copy `.env.example` to `.env` and replace the placeholder values.
3. Run `docker compose up --build`.
4. Verify `http://localhost:8081/event-management-api/api/events/health`.

## Development Workflow

1. Create a focused branch from `main`.
2. Keep business rules in services and SQL access in repositories.
3. Reuse the same service logic for REST and MCP features.
4. Add or update tests for behavior changes.
5. Run `./mvnw verify` before opening a pull request.

Do not commit `.env`, credentials, database dumps, build outputs, or IDE settings.
