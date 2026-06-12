package com.example.eventmanagement.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

class EventManagementMcpFeaturesTest {

    private EventManagementMcpFeatures features;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        features = new EventManagementMcpFeatures(objectMapper);
    }

    @Test
    void exposesEveryRestUseCaseWithoutDuplicateToolNames() {
        Set<String> toolNames = features.tools().stream()
                .map(specification -> specification.tool().name())
                .collect(Collectors.toSet());

        assertEquals(32, features.tools().size());
        assertEquals(features.tools().size(), toolNames.size());
        assertTrue(toolNames.contains("server_health"));
        assertTrue(toolNames.contains("events_register_bulk"));
        assertTrue(toolNames.contains("registrations_check_in"));
        assertTrue(toolNames.contains("audit_logs_list"));
    }

    @Test
    void exposesReadOnlyResourcesAndParameterizedTemplates() {
        Set<String> resourceUris = features.resources().stream()
                .map(specification -> specification.resource().uri())
                .collect(Collectors.toSet());
        Set<String> templateUris = features.resourceTemplates().stream()
                .map(specification -> specification.resourceTemplate().uriTemplate())
                .collect(Collectors.toSet());

        assertEquals(7, resourceUris.size());
        assertEquals(8, templateUris.size());
        assertTrue(resourceUris.contains("event-management://events"));
        assertTrue(resourceUris.contains("event-management://audit-logs"));
        assertTrue(templateUris.contains("event-management://events/{id}/participants.csv"));
        assertTrue(templateUris.contains("event-management://registrations/{id}/status-history"));
    }

    @Test
    void marksDeleteToolsAsDestructive() {
        features.tools().stream()
                .filter(specification -> specification.tool().name().endsWith("_delete"))
                .forEach(specification -> assertTrue(specification.tool().annotations().destructiveHint()));
    }
}
