package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.example.eventmanagement.dto.request.EventRequest;
import com.example.eventmanagement.dto.request.RegisterParticipantRequest;
import com.example.eventmanagement.dto.request.BulkRegistrationRequest;
import com.example.eventmanagement.service.Interface.EventService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class EventMcpFeatures extends McpFeatureSupport {

    private static final String BASE_URI = "event-management://events/";
    private final EventService service;

    EventMcpFeatures(ObjectMapper objectMapper, EventService service) {
        super(objectMapper);
        this.service = service;
    }

    List<SyncToolSpecification> tools() {
        Map<String, Object> idSchema = McpSchemas.object(
                Map.of("id", McpSchemas.integer("Event id")), List.of("id"));
        Map<String, Object> listSchema = McpSchemas.object(Map.of(
                "status", McpSchemas.string("Optional event status filter"),
                "categoryId", McpSchemas.integer("Optional category id filter")), List.of());
        Map<String, Object> searchSchema = McpSchemas.object(Map.of(
                "search", McpSchemas.string("Optional text in title or description"),
                "status", McpSchemas.string("Optional event status filter"),
                "categoryId", McpSchemas.integer("Optional category id filter"),
                "page", McpSchemas.integer("Page number", 1, Integer.MAX_VALUE),
                "size", McpSchemas.integer("Page size", 1, 100)), List.of());
        Map<String, Object> eventSchema = eventSchema(false);
        Map<String, Object> updateEventSchema = eventSchema(true);
        Map<String, Object> registrationSchema = McpSchemas.object(Map.of(
                "eventId", McpSchemas.integer("Event id"),
                "participantId", McpSchemas.integer("Participant id")), List.of("eventId", "participantId"));
        Map<String, Object> bulkSchema = McpSchemas.object(Map.of(
                "eventId", McpSchemas.integer("Event id"),
                "participantIds", McpSchemas.integerArray("Participant ids")), List.of("eventId", "participantIds"));

        return List.of(
                readTool("events_list", "List active events with optional status and category filters", listSchema,
                        args -> service.getAllEvents(arguments.optionalString(args, "status"),
                                arguments.optionalLong(args, "categoryId"))),
                readTool("events_search", "Search and paginate events", searchSchema,
                        args -> service.searchEvents(arguments.optionalString(args, "search"),
                                arguments.optionalString(args, "status"),
                                arguments.optionalLong(args, "categoryId"),
                                arguments.integer(args, "page", 1),
                                arguments.integer(args, "size", 10))),
                readTool("events_get", "Get an event by id", idSchema,
                        args -> service.getEventById(arguments.requiredLong(args, "id"))),
                writeTool("events_create", "Create an event", eventSchema,
                        args -> service.createEvent(arguments.convert(args, EventRequest.class))),
                writeTool("events_update", "Update an event", updateEventSchema,
                        args -> service.updateEvent(arguments.requiredLong(args, "id"),
                                arguments.convert(args, EventRequest.class))),
                deleteTool("events_delete", "Soft-delete an event", idSchema, args -> {
                    Long id = arguments.requiredLong(args, "id");
                    service.deleteEvent(id);
                    return Map.of("deleted", true, "entity", "event", "id", id);
                }),
                writeTool("events_register_participant", "Register one participant for an event", registrationSchema,
                        args -> service.registerParticipant(arguments.requiredLong(args, "eventId"),
                                participantRequest(arguments.requiredLong(args, "participantId")))),
                writeTool("events_register_bulk", "Register multiple participants in one transaction", bulkSchema,
                        args -> service.registerParticipantsBulk(arguments.requiredLong(args, "eventId"),
                                bulkRequest(arguments.requiredLongList(args, "participantIds")))),
                writeTool("events_cancel_registration", "Cancel a participant registration for an event",
                        registrationSchema,
                        args -> service.cancelRegistration(arguments.requiredLong(args, "eventId"),
                                participantRequest(arguments.requiredLong(args, "participantId")))),
                readTool("events_list_participants", "List registered participants for an event", idSchema,
                        args -> service.getEventParticipants(arguments.requiredLong(args, "id"))),
                readTool("events_export_participants_csv", "Export event participants as CSV text", idSchema,
                        args -> service.exportEventParticipantsCsv(arguments.requiredLong(args, "id"))),
                readTool("events_list_available", "List active events with remaining capacity",
                        McpSchemas.emptyObject(), args -> service.getAvailableEvents()),
                readTool("events_get_registration_summary", "Get registration statistics for an event", idSchema,
                        args -> service.getRegistrationSummary(arguments.requiredLong(args, "id"))));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(
                resource("event-management://events", "Events", "All active events", "application/json",
                        () -> service.getAllEvents(null, null)),
                resource("event-management://events/available", "Available events",
                        "Active events with remaining capacity", "application/json", service::getAvailableEvents));
    }

    List<SyncResourceTemplateSpecification> templates() {
        return List.of(
                resourceTemplate(BASE_URI + "{id}", "Event by id", "One event selected by id", "application/json",
                        uri -> service.getEventById(idFromUri(uri, BASE_URI))),
                resourceTemplate(BASE_URI + "{id}/participants", "Event participants",
                        "Registered participants for an event", "application/json",
                        uri -> service.getEventParticipants(idFromUri(uri, BASE_URI, "/participants"))),
                resourceTemplate(BASE_URI + "{id}/participants.csv", "Event participants CSV",
                        "Registered participants for an event in CSV format", "text/csv",
                        uri -> service.exportEventParticipantsCsv(idFromUri(uri, BASE_URI, "/participants.csv"))),
                resourceTemplate(BASE_URI + "{id}/registration-summary", "Event registration summary",
                        "Registration statistics for an event", "application/json",
                        uri -> service.getRegistrationSummary(idFromUri(uri, BASE_URI, "/registration-summary"))));
    }

    private Map<String, Object> eventSchema(boolean includeId) {
        Map<String, Object> properties = new java.util.LinkedHashMap<>();
        if (includeId) {
            properties.put("id", McpSchemas.integer("Event id"));
        }
        properties.put("title", McpSchemas.string("Event title"));
        properties.put("description", McpSchemas.string("Optional event description"));
        properties.put("categoryId", McpSchemas.integer("Category id"));
        properties.put("eventDate", McpSchemas.string("ISO-8601 local date-time, for example 2026-08-15T10:00:00"));
        properties.put("capacity", McpSchemas.integer("Event capacity"));
        properties.put("status", McpSchemas.string("Optional status: ACTIVE, CANCELLED, or COMPLETED"));
        List<String> required = includeId
                ? List.of("id", "title", "categoryId", "eventDate", "capacity")
                : List.of("title", "categoryId", "eventDate", "capacity");
        return McpSchemas.object(properties, required);
    }

    private RegisterParticipantRequest participantRequest(Long participantId) {
        RegisterParticipantRequest request = new RegisterParticipantRequest();
        request.setParticipantId(participantId);
        return request;
    }

    private BulkRegistrationRequest bulkRequest(List<Long> participantIds) {
        BulkRegistrationRequest request = new BulkRegistrationRequest();
        request.setParticipantIds(participantIds);
        return request;
    }
}
