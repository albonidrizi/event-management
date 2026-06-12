package com.example.eventmanagement.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.example.eventmanagement.dto.response.EventCategoryResponse;
import com.example.eventmanagement.dto.response.EventResponse;
import com.example.eventmanagement.dto.response.ParticipantResponse;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

class McpWriteIntegrationTest {

    private final List<Long> registrationIds = new ArrayList<>();
    private final List<Long> eventIds = new ArrayList<>();
    private final List<Long> participantIds = new ArrayList<>();
    private final List<Long> categoryIds = new ArrayList<>();

    private Map<String, SyncToolSpecification> tools;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        tools = new EventManagementMcpFeatures(objectMapper).tools().stream()
                .collect(Collectors.toMap(specification -> specification.tool().name(), specification -> specification));
    }

    @AfterEach
    void cleanUp() throws Exception {
        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            deleteAuditLogs(connection, registrationIds);
            deleteByIds(connection, "registration_status_history", "registration_id", registrationIds);
            deleteByIds(connection, "event_registration", "id", registrationIds);
            deleteByIds(connection, "`event`", "id", eventIds);
            deleteByIds(connection, "participant", "id", participantIds);
            deleteByIds(connection, "event_category", "id", categoryIds);
            connection.commit();
        }
    }

    @Test
    void servesCompleteWriteLifecycleThroughMcpTools() {
        String suffix = String.valueOf(System.nanoTime());

        EventCategoryResponse category = result(callSuccess("categories_create",
                Map.of("name", "MCP Integration " + suffix)));
        categoryIds.add(category.getId());
        EventCategoryResponse updatedCategory = result(callSuccess("categories_update",
                Map.of("id", category.getId(), "name", "MCP Integration Updated " + suffix)));
        assertTrue(updatedCategory.getName().startsWith("MCP Integration Updated"));

        ParticipantResponse first = createParticipant(suffix, "one");
        ParticipantResponse second = createParticipant(suffix, "two");
        ParticipantResponse third = createParticipant(suffix, "three");
        ParticipantResponse updatedParticipant = result(callSuccess("participants_update", Map.of(
                "id", first.getId(),
                "fullName", "MCP Updated One",
                "email", first.getEmail(),
                "phone", "+38970000001")));
        assertEquals("MCP Updated One", updatedParticipant.getFullName());

        EventResponse event = result(callSuccess("events_create", Map.of(
                "title", "MCP Integration Event " + suffix,
                "description", "Full MCP write lifecycle",
                "categoryId", category.getId(),
                "eventDate", LocalDateTime.now().plusYears(1).withNano(0).toString(),
                "capacity", 5,
                "status", "ACTIVE")));
        eventIds.add(event.getId());
        EventResponse updatedEvent = result(callSuccess("events_update", Map.of(
                "id", event.getId(),
                "title", "MCP Integration Event Updated " + suffix,
                "description", "Updated through MCP",
                "categoryId", category.getId(),
                "eventDate", LocalDateTime.now().plusYears(1).plusDays(1).withNano(0).toString(),
                "capacity", 6,
                "status", "ACTIVE")));
        assertEquals(6, updatedEvent.getCapacity());

        RegistrationResponse directRegistration = result(callSuccess("registrations_create", Map.of(
                "eventId", event.getId(),
                "participantId", first.getId(),
                "status", "REGISTERED")));
        registrationIds.add(directRegistration.getId());
        RegistrationResponse checkedIn = result(callSuccess("registrations_check_in",
                Map.of("id", directRegistration.getId())));
        assertEquals("ATTENDED", checkedIn.getStatus());

        RegistrationResponse singleRegistration = result(callSuccess("events_register_participant",
                Map.of("eventId", event.getId(), "participantId", second.getId())));
        registrationIds.add(singleRegistration.getId());
        RegistrationResponse cancelled = result(callSuccess("events_cancel_registration",
                Map.of("eventId", event.getId(), "participantId", second.getId())));
        assertEquals("CANCELLED", cancelled.getStatus());

        RegistrationResponse reactivated = result(callSuccess("events_register_participant",
                Map.of("eventId", event.getId(), "participantId", second.getId())));
        assertEquals("REGISTERED", reactivated.getStatus());

        List<RegistrationResponse> bulkRegistrations = result(callSuccess("events_register_bulk",
                Map.of("eventId", event.getId(), "participantIds", List.of(third.getId()))));
        RegistrationResponse bulkRegistration = bulkRegistrations.get(0);
        registrationIds.add(bulkRegistration.getId());
        RegistrationResponse updatedRegistration = result(callSuccess("registrations_update", Map.of(
                "id", bulkRegistration.getId(),
                "eventId", event.getId(),
                "participantId", third.getId(),
                "status", "CANCELLED")));
        assertEquals("CANCELLED", updatedRegistration.getStatus());

        List<?> history = result(callSuccess("registrations_status_history", Map.of("id", directRegistration.getId())));
        assertFalse(history.isEmpty());

        for (Long registrationId : List.copyOf(registrationIds)) {
            callSuccess("registrations_delete", Map.of("id", registrationId));
        }
        callSuccess("events_delete", Map.of("id", event.getId()));
        callSuccess("participants_delete", Map.of("id", first.getId()));
        callSuccess("participants_delete", Map.of("id", second.getId()));
        callSuccess("participants_delete", Map.of("id", third.getId()));
        callSuccess("categories_delete", Map.of("id", category.getId()));
    }

    @Test
    void returnsStructuredValidationErrorsForInvalidWrites() {
        CallToolResult result = call("events_create", Map.of("title", "Missing required fields"));

        assertTrue(result.isError());
        assertEquals("VALIDATION_ERROR", structured(result).get("errorCode"));
    }

    private ParticipantResponse createParticipant(String suffix, String label) {
        ParticipantResponse participant = result(callSuccess("participants_create", Map.of(
                "fullName", "MCP Integration " + label,
                "email", "mcp-integration-" + label + "-" + suffix + "@example.com",
                "phone", "+38970000000")));
        participantIds.add(participant.getId());
        return participant;
    }

    private CallToolResult callSuccess(String name, Map<String, Object> arguments) {
        CallToolResult result = call(name, arguments);
        assertFalse(result.isError(), () -> name + " returned " + result.content());
        return result;
    }

    private CallToolResult call(String name, Map<String, Object> arguments) {
        return tools.get(name).callHandler().apply(null, new CallToolRequest(name, arguments));
    }

    @SuppressWarnings("unchecked")
    private static <T> T result(CallToolResult result) {
        return (T) structured(result).get("result");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> structured(CallToolResult result) {
        return (Map<String, Object>) result.structuredContent();
    }

    private static void deleteAuditLogs(Connection connection, List<Long> registrationIds) throws Exception {
        if (registrationIds.isEmpty()) {
            return;
        }

        String placeholders = registrationIds.stream().map(id -> "?").collect(Collectors.joining(", "));
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM audit_log WHERE entity_name = 'event_registration' AND entity_id IN ("
                        + placeholders + ")")) {
            for (int index = 0; index < registrationIds.size(); index++) {
                statement.setLong(index + 1, registrationIds.get(index));
            }
            statement.executeUpdate();
        }
    }

    private static void deleteByIds(Connection connection, String table, String column, List<Long> ids)
            throws Exception {
        if (ids.isEmpty()) {
            return;
        }

        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM " + table + " WHERE " + column + " IN (" + placeholders + ")")) {
            for (int index = 0; index < ids.size(); index++) {
                statement.setLong(index + 1, ids.get(index));
            }
            statement.executeUpdate();
        }
    }
}
