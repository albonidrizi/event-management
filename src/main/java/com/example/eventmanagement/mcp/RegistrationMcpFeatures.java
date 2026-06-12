package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.example.eventmanagement.dto.request.RegistrationRequest;
import com.example.eventmanagement.service.Interface.RegistrationService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class RegistrationMcpFeatures extends McpFeatureSupport {

    private static final String BASE_URI = "event-management://registrations/";
    private final RegistrationService service;

    RegistrationMcpFeatures(ObjectMapper objectMapper, RegistrationService service) {
        super(objectMapper);
        this.service = service;
    }

    List<SyncToolSpecification> tools() {
        Map<String, Object> idSchema = McpSchemas.object(
                Map.of("id", McpSchemas.integer("Registration id")), List.of("id"));
        Map<String, Object> createSchema = McpSchemas.object(Map.of(
                "eventId", McpSchemas.integer("Event id"),
                "participantId", McpSchemas.integer("Participant id"),
                "status", McpSchemas.string("Optional registration status")), List.of("eventId", "participantId"));
        Map<String, Object> updateSchema = McpSchemas.object(Map.of(
                "id", McpSchemas.integer("Registration id"),
                "eventId", McpSchemas.integer("Event id"),
                "participantId", McpSchemas.integer("Participant id"),
                "status", McpSchemas.string("Registration status")),
                List.of("id", "eventId", "participantId", "status"));
        return List.of(
                readTool("registrations_list", "List all registrations", McpSchemas.emptyObject(),
                        args -> service.getAllRegistrations()),
                readTool("registrations_get", "Get a registration by id", idSchema,
                        args -> service.getRegistrationById(arguments.requiredLong(args, "id"))),
                writeTool("registrations_create", "Create a registration", createSchema,
                        args -> service.createRegistration(arguments.convert(args, RegistrationRequest.class))),
                writeTool("registrations_update", "Update a registration", updateSchema,
                        args -> service.updateRegistration(arguments.requiredLong(args, "id"),
                                arguments.convert(args, RegistrationRequest.class))),
                deleteTool("registrations_delete", "Delete a registration", idSchema, args -> {
                    Long id = arguments.requiredLong(args, "id");
                    service.deleteRegistration(id);
                    return Map.of("deleted", true, "entity", "registration", "id", id);
                }),
                writeTool("registrations_check_in", "Check in a registered participant", idSchema,
                        args -> service.checkIn(arguments.requiredLong(args, "id"))),
                readTool("registrations_status_history", "Get registration status history", idSchema,
                        args -> service.getStatusHistory(arguments.requiredLong(args, "id"))));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(resource("event-management://registrations", "Registrations",
                "All event registrations", "application/json", service::getAllRegistrations));
    }

    List<SyncResourceTemplateSpecification> templates() {
        return List.of(
                resourceTemplate(BASE_URI + "{id}", "Registration by id",
                        "One registration selected by id", "application/json",
                        uri -> service.getRegistrationById(idFromUri(uri, BASE_URI))),
                resourceTemplate(BASE_URI + "{id}/status-history", "Registration status history",
                        "Status changes for one registration", "application/json",
                        uri -> service.getStatusHistory(idFromUri(uri, BASE_URI, "/status-history"))));
    }
}
