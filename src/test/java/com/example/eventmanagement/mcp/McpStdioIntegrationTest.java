package com.example.eventmanagement.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpAsyncClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceRequest;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import reactor.core.publisher.Flux;

class McpStdioIntegrationTest {

    @Test
    void initializesAndServesCapabilitiesOverStdio() {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        String javaCommand = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        ServerParameters parameters = ServerParameters.builder(javaCommand)
                .args("-cp", classPath, EventManagementMcpServer.class.getName())
                .build();
        StdioClientTransport transport = new StdioClientTransport(parameters, jsonMapper);
        transport.setStdErrorHandler(message -> {
            // The child process may emit harmless logging-provider warnings on stderr.
        });

        McpSyncClient client = McpClient.sync(transport)
                .initializationTimeout(Duration.ofSeconds(10))
                .requestTimeout(Duration.ofSeconds(10))
                .build();
        try {
            assertEquals("event-management-mcp", client.initialize().serverInfo().name());
            assertEquals(32, client.listTools().tools().size());
            assertEquals(7, client.listResources().resources().size());
            assertEquals(8, client.listResourceTemplates().resourceTemplates().size());
            assertFalse(client.callTool(new CallToolRequest("server_health", Map.of())).isError());
            assertEquals(1, client.readResource(new ReadResourceRequest("event-management://health")).contents().size());
            assertFalse(client.callTool(new CallToolRequest("participants_list", Map.of())).isError());
            assertFalse(client.callTool(new CallToolRequest("participants_get", Map.of("id", 1))).isError());
            assertTrue(client.readResource(new ReadResourceRequest("event-management://participants")).contents().size() > 0);
        } finally {
            client.closeGracefully();
        }
    }

    @Test
    void exitsWhenStdioClientDisconnects() throws Exception {
        String javaCommand = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(javaCommand, "-cp", classPath, EventManagementMcpServer.class.getName())
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();

        try {
            process.getOutputStream().close();
            assertTrue(process.waitFor(5, TimeUnit.SECONDS), "MCP server should exit after stdin is closed");
            assertEquals(0, process.exitValue());
        } finally {
            process.destroyForcibly();
        }
    }

    @Test
    void servesConcurrentToolCallsOverOneStdioConnection() {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        String javaCommand = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        ServerParameters parameters = ServerParameters.builder(javaCommand)
                .args("-cp", classPath, EventManagementMcpServer.class.getName())
                .build();
        StdioClientTransport transport = new StdioClientTransport(parameters, jsonMapper);
        transport.setStdErrorHandler(message -> {
            // The child process may emit harmless logging-provider warnings on stderr.
        });

        McpAsyncClient client = McpClient.async(transport)
                .initializationTimeout(Duration.ofSeconds(10))
                .requestTimeout(Duration.ofSeconds(40))
                .build();
        try {
            client.initialize().block(Duration.ofSeconds(10));
            List<Boolean> errors = Flux.range(1, 12)
                    .flatMap(id -> client.callTool(
                            new CallToolRequest("events_get_registration_summary", Map.of("id", id))), 12)
                    .map(result -> result.isError())
                    .collectList()
                    .block(Duration.ofSeconds(45));

            assertEquals(12, errors.size());
            assertTrue(errors.stream().noneMatch(Boolean::booleanValue));
        } finally {
            client.closeGracefully().block(Duration.ofSeconds(10));
        }
    }

    @Test
    void servesEveryReadToolAndResourceOverStdio() throws Exception {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        String javaCommand = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        ServerParameters parameters = ServerParameters.builder(javaCommand)
                .args("-cp", classPath, EventManagementMcpServer.class.getName())
                .build();
        StdioClientTransport transport = new StdioClientTransport(parameters, jsonMapper);
        transport.setStdErrorHandler(message -> {
            // The child process may emit harmless logging-provider warnings on stderr.
        });

        McpSyncClient client = McpClient.sync(transport)
                .initializationTimeout(Duration.ofSeconds(10))
                .requestTimeout(Duration.ofSeconds(20))
                .build();
        try {
            client.initialize();

            assertToolSucceeds(client, "server_health", Map.of());
            assertToolSucceeds(client, "categories_list", Map.of());
            assertToolSucceeds(client, "categories_get", Map.of("id", 1));
            assertToolSucceeds(client, "participants_list", Map.of());
            assertToolSucceeds(client, "participants_get", Map.of("id", 1));
            assertToolSucceeds(client, "events_list", Map.of());
            assertToolSucceeds(client, "events_search", Map.of("page", 1, "size", 100));
            assertToolSucceeds(client, "events_get", Map.of("id", 1));
            assertToolSucceeds(client, "events_list_participants", Map.of("id", 1));
            assertToolSucceeds(client, "events_export_participants_csv", Map.of("id", 1));
            assertToolSucceeds(client, "events_list_available", Map.of());
            assertToolSucceeds(client, "events_get_registration_summary", Map.of("id", 1));
            assertToolSucceeds(client, "registrations_list", Map.of());
            assertToolSucceeds(client, "registrations_get", Map.of("id", 1));
            assertToolSucceeds(client, "registrations_status_history", Map.of("id", 1));
            assertToolSucceeds(client, "audit_logs_list", Map.of());

            List<String> resourceUris = List.of(
                    "event-management://health",
                    "event-management://categories",
                    "event-management://participants",
                    "event-management://events",
                    "event-management://events/available",
                    "event-management://registrations",
                    "event-management://audit-logs",
                    "event-management://categories/1",
                    "event-management://participants/1",
                    "event-management://events/1",
                    "event-management://events/1/participants",
                    "event-management://events/1/participants.csv",
                    "event-management://events/1/registration-summary",
                    "event-management://registrations/1",
                    "event-management://registrations/1/status-history");

            for (String uri : resourceUris) {
                assertResourceSucceeds(client, uri);
            }

            assertToolListMatchesDatabase(client, "categories_list", Map.of(),
                    "SELECT COUNT(*) FROM event_category WHERE is_active = TRUE");
            assertToolListMatchesDatabase(client, "participants_list", Map.of(),
                    "SELECT COUNT(*) FROM participant WHERE is_active = TRUE");
            assertToolListMatchesDatabase(client, "events_list", Map.of(),
                    "SELECT COUNT(*) FROM `event` WHERE is_active = TRUE");
            assertToolListMatchesDatabase(client, "registrations_list", Map.of(),
                    "SELECT COUNT(*) FROM event_registration");
            assertToolListMatchesDatabase(client, "audit_logs_list", Map.of(),
                    "SELECT COUNT(*) FROM audit_log");
            assertToolListMatchesDatabase(client, "events_list_participants", Map.of("id", 1),
                    "SELECT COUNT(*) FROM event_registration r JOIN participant p ON p.id = r.participant_id "
                            + "WHERE r.event_id = 1 AND r.status <> 'CANCELLED' AND p.is_active = TRUE");
            assertToolListMatchesDatabase(client, "registrations_status_history", Map.of("id", 1),
                    "SELECT COUNT(*) FROM registration_status_history WHERE registration_id = 1");

            assertResourceListMatchesDatabase(client, objectMapper, "event-management://categories",
                    "SELECT COUNT(*) FROM event_category WHERE is_active = TRUE");
            assertResourceListMatchesDatabase(client, objectMapper, "event-management://participants",
                    "SELECT COUNT(*) FROM participant WHERE is_active = TRUE");
            assertResourceListMatchesDatabase(client, objectMapper, "event-management://events",
                    "SELECT COUNT(*) FROM `event` WHERE is_active = TRUE");
            assertResourceListMatchesDatabase(client, objectMapper, "event-management://registrations",
                    "SELECT COUNT(*) FROM event_registration");
            assertResourceListMatchesDatabase(client, objectMapper, "event-management://audit-logs",
                    "SELECT COUNT(*) FROM audit_log");
        } finally {
            client.closeGracefully();
        }
    }

    private static void assertToolSucceeds(McpSyncClient client, String name, Map<String, Object> arguments) {
        var result = client.callTool(new CallToolRequest(name, arguments));
        assertFalse(result.isError(), () -> name + " returned: " + result.content());
        assertNotNull(result.structuredContent(), () -> name + " should return structured content");
    }

    private static void assertResourceSucceeds(McpSyncClient client, String uri) {
        var result = client.readResource(new ReadResourceRequest(uri));
        assertFalse(result.contents().isEmpty(), () -> uri + " should return content");
        String text = ((TextResourceContents) result.contents().get(0)).text();
        assertFalse(text.contains("\"errorCode\""), () -> uri + " returned: " + text);
    }

    @SuppressWarnings("unchecked")
    private static void assertToolListMatchesDatabase(McpSyncClient client, String name, Map<String, Object> arguments,
                                                      String countSql) throws Exception {
        var result = client.callTool(new CallToolRequest(name, arguments));
        assertFalse(result.isError(), () -> name + " returned: " + result.content());
        Object value = ((Map<String, Object>) result.structuredContent()).get("result");
        assertTrue(value instanceof List<?>, () -> name + " should return a list");
        assertEquals(countRows(countSql), ((List<?>) value).size(), name + " row count should match MySQL");
    }

    private static void assertResourceListMatchesDatabase(McpSyncClient client, ObjectMapper objectMapper, String uri,
                                                          String countSql) throws Exception {
        var result = client.readResource(new ReadResourceRequest(uri));
        String text = ((TextResourceContents) result.contents().get(0)).text();
        assertTrue(objectMapper.readTree(text).isArray(), () -> uri + " should return a JSON array");
        assertEquals(countRows(countSql), objectMapper.readTree(text).size(), uri + " row count should match MySQL");
    }

    private static int countRows(String sql) throws Exception {
        try (Connection connection = DatabaseConfig.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }
}
