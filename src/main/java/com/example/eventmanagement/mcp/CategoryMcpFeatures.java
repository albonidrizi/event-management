package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.example.eventmanagement.dto.request.EventCategoryRequest;
import com.example.eventmanagement.service.Interface.EventCategoryService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;

final class CategoryMcpFeatures extends McpFeatureSupport {

    private static final String BASE_URI = "event-management://categories/";
    private final EventCategoryService service;

    CategoryMcpFeatures(ObjectMapper objectMapper, EventCategoryService service) {
        super(objectMapper);
        this.service = service;
    }

    List<SyncToolSpecification> tools() {
        Map<String, Object> idSchema = McpSchemas.object(
                Map.of("id", McpSchemas.integer("Category id")), List.of("id"));
        Map<String, Object> createSchema = McpSchemas.object(
                Map.of("name", McpSchemas.string("Category name")), List.of("name"));
        Map<String, Object> updateSchema = McpSchemas.object(
                Map.of("id", McpSchemas.integer("Category id"), "name", McpSchemas.string("Category name")),
                List.of("id", "name"));
        return List.of(
                readTool("categories_list", "List all active event categories", McpSchemas.emptyObject(),
                        args -> service.getAllCategories()),
                readTool("categories_get", "Get an event category by id", idSchema,
                        args -> service.getCategoryById(arguments.requiredLong(args, "id"))),
                writeTool("categories_create", "Create an event category", createSchema,
                        args -> service.createCategory(arguments.convert(args, EventCategoryRequest.class))),
                writeTool("categories_update", "Update an event category", updateSchema,
                        args -> service.updateCategory(arguments.requiredLong(args, "id"),
                                arguments.convert(args, EventCategoryRequest.class))),
                deleteTool("categories_delete", "Soft-delete an event category", idSchema, args -> {
                    Long id = arguments.requiredLong(args, "id");
                    service.deleteCategory(id);
                    return Map.of("deleted", true, "entity", "event-category", "id", id);
                }));
    }

    List<SyncResourceSpecification> resources() {
        return List.of(resource("event-management://categories", "Event categories",
                "All active event categories", "application/json", service::getAllCategories));
    }

    List<SyncResourceTemplateSpecification> templates() {
        return List.of(resourceTemplate(BASE_URI + "{id}", "Event category by id",
                "One event category selected by id", "application/json",
                uri -> service.getCategoryById(idFromUri(uri, BASE_URI))));
    }
}
