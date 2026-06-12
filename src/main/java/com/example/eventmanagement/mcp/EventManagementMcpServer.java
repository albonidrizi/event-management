package com.example.eventmanagement.mcp;

import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;

public final class EventManagementMcpServer {

    private EventManagementMcpServer() {
    }

    public static void main(String[] args) {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        StdioServerTransportProvider transport = new StdioServerTransportProvider(jsonMapper);
        EventManagementMcpFeatures features = new EventManagementMcpFeatures(objectMapper);

        McpSyncServer server = McpServer.sync(transport)
                .jsonMapper(jsonMapper)
                .serverInfo("event-management-mcp", "1.0.0")
                .instructions("Manage event categories, events, participants, registrations, check-in, and reports.")
                .capabilities(ServerCapabilities.builder()
                        .tools(false)
                        .resources(false, false)
                        .build())
                // Stdio has a single outbound writer, so synchronous handlers must complete in request order.
                .immediateExecution(true)
                .validateToolInputs(true)
                .tools(features.tools())
                .resources(features.resources())
                .resourceTemplates(features.resourceTemplates())
                .build();

        Runtime.getRuntime().addShutdownHook(new Thread(server::closeGracefully));
    }
}
