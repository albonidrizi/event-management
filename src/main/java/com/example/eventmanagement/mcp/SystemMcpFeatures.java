package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class SystemMcpFeatures extends McpFeatureSupport {

    SystemMcpFeatures(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    List<SyncToolSpecification> tools() {
        return List.of(readTool("server_health", "Check whether the MCP server is running",
                McpSchemas.emptyObject(), args -> health()));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(resource("event-management://health", "Server health",
                "Event Management MCP server health", "application/json", this::health));
    }

    private Map<String, String> health() {
        return Map.of("status", "MCP server is running");
    }
}
