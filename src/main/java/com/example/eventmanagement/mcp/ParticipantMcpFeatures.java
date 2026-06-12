package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.example.eventmanagement.dto.request.ParticipantRequest;
import com.example.eventmanagement.service.Interface.ParticipantService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class ParticipantMcpFeatures extends McpFeatureSupport {

    private static final String BASE_URI = "event-management://participants/";
    private final ParticipantService service;

    ParticipantMcpFeatures(ObjectMapper objectMapper, ParticipantService service) {
        super(objectMapper);
        this.service = service;
    }

    List<SyncToolSpecification> tools() {
        Map<String, Object> idSchema = McpSchemas.object(
                Map.of("id", McpSchemas.integer("Participant id")), List.of("id"));
        Map<String, Object> participantSchema = McpSchemas.object(Map.of(
                "fullName", McpSchemas.string("Participant full name"),
                "email", McpSchemas.string("Participant email"),
                "phone", McpSchemas.string("Participant phone")), List.of("fullName", "email"));
        Map<String, Object> updateSchema = McpSchemas.object(Map.of(
                "id", McpSchemas.integer("Participant id"),
                "fullName", McpSchemas.string("Participant full name"),
                "email", McpSchemas.string("Participant email"),
                "phone", McpSchemas.string("Participant phone")), List.of("id", "fullName", "email"));
        return List.of(
                readTool("participants_list", "List all active participants", McpSchemas.emptyObject(),
                        args -> service.getAllParticipants()),
                readTool("participants_get", "Get a participant by id", idSchema,
                        args -> service.getParticipantById(arguments.requiredLong(args, "id"))),
                writeTool("participants_create", "Create a participant", participantSchema,
                        args -> service.createParticipant(arguments.convert(args, ParticipantRequest.class))),
                writeTool("participants_update", "Update a participant", updateSchema,
                        args -> service.updateParticipant(arguments.requiredLong(args, "id"),
                                arguments.convert(args, ParticipantRequest.class))),
                deleteTool("participants_delete", "Soft-delete a participant", idSchema, args -> {
                    Long id = arguments.requiredLong(args, "id");
                    service.deleteParticipant(id);
                    return Map.of("deleted", true, "entity", "participant", "id", id);
                }));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(resource("event-management://participants", "Participants",
                "All active participants", "application/json", service::getAllParticipants));
    }

    List<SyncResourceTemplateSpecification> templates() {
        return List.of(resourceTemplate(BASE_URI + "{id}", "Participant by id",
                "One participant selected by id", "application/json",
                uri -> service.getParticipantById(idFromUri(uri, BASE_URI))));
    }
}
