package com.example.eventmanagement.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
}
