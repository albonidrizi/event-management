package com.example.eventmanagement.mcp;

import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncResourceTemplateSpecification;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.Resource;
import io.modelcontextprotocol.spec.McpSchema.ResourceTemplate;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;

abstract class McpFeatureSupport {

    protected final McpArguments arguments;
    protected final McpResultFactory results;

    McpFeatureSupport(ObjectMapper objectMapper) {
        this.arguments = new McpArguments(objectMapper);
        this.results = new McpResultFactory(objectMapper);
    }

    protected SyncToolSpecification readTool(String name, String description, Map<String, Object> inputSchema,
                                             Function<Map<String, Object>, Object> handler) {
        return tool(name, description, inputSchema, readOnlyAnnotations(), handler);
    }

    protected SyncToolSpecification writeTool(String name, String description, Map<String, Object> inputSchema,
                                              Function<Map<String, Object>, Object> handler) {
        return tool(name, description, inputSchema, writeAnnotations(), handler);
    }

    protected SyncToolSpecification deleteTool(String name, String description, Map<String, Object> inputSchema,
                                               Function<Map<String, Object>, Object> handler) {
        return tool(name, description, inputSchema, deleteAnnotations(), handler);
    }

    protected SyncResourceSpecification resource(String uri, String name, String description, String mimeType,
                                                 Supplier<Object> handler) {
        Resource resource = Resource.builder(uri, name)
                .description(description)
                .mimeType(mimeType)
                .build();
        return new SyncResourceSpecification(resource, (exchange, request) -> {
            try {
                return results.resource(request.uri(), mimeType, handler.get());
            } catch (RuntimeException e) {
                return results.resourceFailure(request.uri(), e);
            }
        });
    }

    protected SyncResourceTemplateSpecification resourceTemplate(String uriTemplate, String name, String description,
                                                                 String mimeType, Function<String, Object> handler) {
        ResourceTemplate template = ResourceTemplate.builder(uriTemplate, name)
                .description(description)
                .mimeType(mimeType)
                .build();
        return new SyncResourceTemplateSpecification(template, (exchange, request) -> {
            try {
                return results.resource(request.uri(), mimeType, handler.apply(request.uri()));
            } catch (RuntimeException e) {
                return results.resourceFailure(request.uri(), e);
            }
        });
    }

    protected Long idFromUri(String uri, String prefix) {
        return idFromUri(uri, prefix, "");
    }

    protected Long idFromUri(String uri, String prefix, String suffix) {
        if (!uri.startsWith(prefix) || !uri.endsWith(suffix)) {
            throw new IllegalArgumentException("Invalid resource URI: " + uri);
        }
        int end = suffix.isEmpty() ? uri.length() : uri.length() - suffix.length();
        String value = uri.substring(prefix.length(), end);
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Resource URI must contain a numeric id");
        }
    }

    private SyncToolSpecification tool(String name, String description, Map<String, Object> inputSchema,
                                       ToolAnnotations annotations, Function<Map<String, Object>, Object> handler) {
        Tool tool = Tool.builder(name)
                .description(description)
                .inputSchema(inputSchema)
                .annotations(annotations)
                .build();
        return new SyncToolSpecification(tool, (exchange, request) -> {
            try {
                return results.success(handler.apply(request.arguments()));
            } catch (RuntimeException e) {
                return results.failure(e);
            }
        });
    }

    private ToolAnnotations readOnlyAnnotations() {
        return ToolAnnotations.builder()
                .readOnlyHint(true)
                .destructiveHint(false)
                .idempotentHint(true)
                .openWorldHint(false)
                .build();
    }

    private ToolAnnotations writeAnnotations() {
        return ToolAnnotations.builder()
                .readOnlyHint(false)
                .destructiveHint(false)
                .idempotentHint(false)
                .openWorldHint(false)
                .build();
    }

    private ToolAnnotations deleteAnnotations() {
        return ToolAnnotations.builder()
                .readOnlyHint(false)
                .destructiveHint(true)
                .idempotentHint(true)
                .openWorldHint(false)
                .build();
    }
}
