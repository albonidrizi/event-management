# Event Management MCP Server

The project includes a Model Context Protocol server that exposes the same business use-cases as the REST resources.

```text
REST Resource -> Service -> Repository -> MySQL
MCP Feature   -> Service -> Repository -> MySQL
```

The MCP server uses the official Java MCP SDK and communicates over `stdio`. It runs as a separate process while sharing the existing DTOs, validation, transactions, services, and repositories.

## Requirements

- Java 17+
- Maven 3.9+
- MySQL with `schema.sql` applied

The MCP process reads the same database settings as the REST API:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
```

## Build

```bash
mvn clean package
```

This creates the REST API and both MCP transports:

```text
target/event-management-api.war
target/event-management-mcp.jar
target/event-management-mcp-http.jar
```

Run the stdio MCP server directly:

```bash
java -jar target/event-management-mcp.jar
```

The process communicates through stdin/stdout, so it is normally started by an MCP client instead of a terminal user.

Run the Streamable HTTP MCP server for ChatGPT:

```bash
java -jar target/event-management-mcp-http.jar
```

Default endpoint:

```text
http://127.0.0.1:8090/mcp
```

Override the bind address or port with:

```text
MCP_HTTP_HOST
MCP_HTTP_PORT
MCP_HTTP_BEARER_TOKEN
```

The HTTP server is safe by default:

- Localhost binding can run without authentication for local clients.
- Setting `MCP_HTTP_BEARER_TOKEN` requires `Authorization: Bearer <token>` on every MCP request.
- Non-localhost binding is rejected unless a Bearer token is configured.
- `MCP_HTTP_ALLOW_INSECURE_REMOTE=true` bypasses that guard only for temporary demos with non-sensitive test data.
- Requests containing an `Origin` header are rejected because this endpoint is designed for MCP clients, not browsers.

## Client Configuration

Use an absolute path to the generated jar:

```json
{
  "mcpServers": {
    "event-management": {
      "command": "java",
      "args": [
        "-jar",
        "C:\\absolute\\path\\to\\target\\event-management-mcp.jar"
      ],
      "env": {
        "DB_URL": "jdbc:mysql://localhost:3306/event_management?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        "DB_USERNAME": "root",
        "DB_PASSWORD": "your-password"
      }
    }
  }
}
```

## Connect ChatGPT

ChatGPT requires an HTTPS-accessible remote MCP endpoint. For local development, start the HTTP server and expose it with a temporary tunnel:

```bash
java -jar target/event-management-mcp-http.jar
ngrok http 8090
```

Then enable developer mode in ChatGPT and create a custom app/connector using:

```text
https://your-ngrok-domain.ngrok.app/mcp
```

For a temporary ChatGPT demo, the localhost server can be exposed through an HTTPS tunnel and must contain only non-sensitive test data. Bearer token mode is available for MCP clients that support custom request headers. Use OAuth 2.1, stable HTTPS, network restrictions, and a least-privilege database user before exposing production data.

## Connect Claude Code

From the project directory, register the local stdio server:

```bash
claude mcp add --transport stdio --scope local event-management -- java -jar target/event-management-mcp.jar
```

Verify the connection:

```bash
claude mcp list
```

Inside Claude Code, use `/mcp` to inspect the server and its tools.

## Connect GitHub Copilot in VS Code

The repository includes:

```text
.vscode/mcp.json
```

Open the project in VS Code, open Copilot Chat, select `Agent`, and enable `event-management` from the tools picker. VS Code starts the local stdio server automatically.

## Capabilities

MCP tools cover all REST operations:

- Health check
- Category, participant, event, and registration CRUD
- Event filtering, search, and pagination
- Single and bulk participant registration
- Registration cancellation and check-in
- Available events, event participants, CSV export, and registration summary
- Registration status history and audit logs

Read-only data is also available through MCP resources:

```text
event-management://health
event-management://categories
event-management://participants
event-management://events
event-management://events/available
event-management://registrations
event-management://audit-logs
```

Parameterized resources use URI templates:

```text
event-management://categories/{id}
event-management://participants/{id}
event-management://events/{id}
event-management://events/{id}/participants
event-management://events/{id}/participants.csv
event-management://events/{id}/registration-summary
event-management://registrations/{id}
event-management://registrations/{id}/status-history
```

Business and validation errors are returned as MCP tool errors with `errorCode` and `message`.
