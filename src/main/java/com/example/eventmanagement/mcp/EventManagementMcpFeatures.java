package com.example.eventmanagement.mcp;

import java.util.ArrayList;
import java.util.List;

import com.example.eventmanagement.service.EventCategoryServiceImpl;
import com.example.eventmanagement.service.EventServiceImpl;
import com.example.eventmanagement.service.ParticipantServiceImpl;
import com.example.eventmanagement.service.RegistrationServiceImpl;
import com.example.eventmanagement.service.AuditLogServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

public final class EventManagementMcpFeatures {

    private final List<SyncToolSpecification> tools;
    private final List<SyncResourceSpecification> resources;
    private final List<SyncResourceTemplateSpecification> resourceTemplates;

    public EventManagementMcpFeatures(ObjectMapper objectMapper) {
        SystemMcpFeatures system = new SystemMcpFeatures(objectMapper);
        CategoryMcpFeatures categories = new CategoryMcpFeatures(objectMapper, new EventCategoryServiceImpl());
        ParticipantMcpFeatures participants = new ParticipantMcpFeatures(objectMapper, new ParticipantServiceImpl());
        EventMcpFeatures events = new EventMcpFeatures(objectMapper, new EventServiceImpl());
        RegistrationMcpFeatures registrations = new RegistrationMcpFeatures(objectMapper, new RegistrationServiceImpl());
        AuditLogMcpFeatures auditLogs = new AuditLogMcpFeatures(objectMapper, new AuditLogServiceImpl());

        this.tools = combine(
                system.tools(),
                categories.tools(),
                participants.tools(),
                events.tools(),
                registrations.tools(),
                auditLogs.tools());
        this.resources = combine(
                system.resources(),
                categories.resources(),
                participants.resources(),
                events.resources(),
                registrations.resources(),
                auditLogs.resources());
        this.resourceTemplates = combine(
                categories.templates(),
                participants.templates(),
                events.templates(),
                registrations.templates());
    }

    public List<SyncToolSpecification> tools() {
        return tools;
    }

    public List<SyncResourceSpecification> resources() {
        return resources;
    }

    public List<SyncResourceTemplateSpecification> resourceTemplates() {
        return resourceTemplates;
    }

    @SafeVarargs
    private static <T> List<T> combine(List<T>... groups) {
        List<T> combined = new ArrayList<>();
        for (List<T> group : groups) {
            combined.addAll(group);
        }
        return List.copyOf(combined);
    }
}
