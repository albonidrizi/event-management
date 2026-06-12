package com.example.eventmanagement.mcp;

import java.util.List;

import com.example.eventmanagement.service.Interface.AuditLogService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class AuditLogMcpFeatures extends McpFeatureSupport {

    private final AuditLogService service;

    AuditLogMcpFeatures(ObjectMapper objectMapper, AuditLogService service) {
        super(objectMapper);
        this.service = service;
    }

    List<SyncToolSpecification> tools() {
        return List.of(readTool("audit_logs_list", "List audit log entries", McpSchemas.emptyObject(),
                args -> service.getAuditLogs()));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(resource("event-management://audit-logs", "Audit logs",
                "Registration action audit log", "application/json", service::getAuditLogs));
    }
}
