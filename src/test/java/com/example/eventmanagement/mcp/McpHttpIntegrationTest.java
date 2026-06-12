package com.example.eventmanagement.mcp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;

class McpHttpIntegrationTest {

    @Test
    void initializesAndServesToolsOverStreamableHttp() throws Exception {
        try (EventManagementMcpHttpServer server = EventManagementMcpHttpServer.start("127.0.0.1", 0)) {
            ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                    .getContext(Object.class)
                    .copy()
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
            JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
            HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport
                    .builder("http://127.0.0.1:" + server.port())
                    .endpoint(EventManagementMcpHttpServer.MCP_ENDPOINT)
                    .jsonMapper(jsonMapper)
                    .build();

            McpSyncClient client = McpClient.sync(transport)
                    .initializationTimeout(Duration.ofSeconds(10))
                    .requestTimeout(Duration.ofSeconds(20))
                    .build();
            try {
                assertEquals("event-management-mcp", client.initialize().serverInfo().name());
                assertEquals(32, client.listTools().tools().size());
                assertEquals(7, client.listResources().resources().size());
                assertEquals(8, client.listResourceTemplates().resourceTemplates().size());
                assertFalse(client.callTool(new CallToolRequest("server_health", Map.of())).isError());
                assertFalse(client.callTool(new CallToolRequest("participants_list", Map.of())).isError());
            } finally {
                client.closeGracefully();
            }
        }
    }

    @Test
    void protectsHttpTransportWithBearerToken() throws Exception {
        try (EventManagementMcpHttpServer server = EventManagementMcpHttpServer.start("127.0.0.1", 0, "test-token")) {
            McpSyncClient unauthorizedClient = createClient(server.port(), null);
            try {
                assertThrows(RuntimeException.class, unauthorizedClient::initialize);
            } finally {
                unauthorizedClient.closeGracefully();
            }

            McpSyncClient authorizedClient = createClient(server.port(), "test-token");
            try {
                assertEquals("event-management-mcp", authorizedClient.initialize().serverInfo().name());
                assertFalse(authorizedClient.callTool(new CallToolRequest("server_health", Map.of())).isError());
            } finally {
                authorizedClient.closeGracefully();
            }
        }
    }

    @Test
    void rejectsBrowserOriginsAndUnsafeRemoteBinding() throws Exception {
        assertDoesNotThrow(() -> EventManagementMcpHttpServer.validateRemoteSecurity("127.0.0.1", null, false));
        assertDoesNotThrow(() -> EventManagementMcpHttpServer.validateRemoteSecurity("0.0.0.0", "test-token", false));
        assertDoesNotThrow(() -> EventManagementMcpHttpServer.validateRemoteSecurity("0.0.0.0", null, true));
        assertThrows(IllegalStateException.class,
                () -> EventManagementMcpHttpServer.validateRemoteSecurity("0.0.0.0", null, false));

        try (EventManagementMcpHttpServer server = EventManagementMcpHttpServer.start("127.0.0.1", 0)) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + server.port() + EventManagementMcpHttpServer.MCP_ENDPOINT))
                    .header("Origin", "https://untrusted.example")
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(403, response.statusCode());
        }
    }

    private static McpSyncClient createClient(int port, String bearerToken) {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        var transportBuilder = HttpClientStreamableHttpTransport
                .builder("http://127.0.0.1:" + port)
                .endpoint(EventManagementMcpHttpServer.MCP_ENDPOINT)
                .jsonMapper(jsonMapper);

        if (bearerToken != null) {
            transportBuilder.requestBuilder(HttpRequest.newBuilder()
                    .header("Authorization", "Bearer " + bearerToken));
        }

        return McpClient.sync(transportBuilder.build())
                .initializationTimeout(Duration.ofSeconds(10))
                .requestTimeout(Duration.ofSeconds(20))
                .build();
    }
}
