package com.example.eventmanagement.mcp;

import java.util.List;
import java.util.Map;

import com.example.eventmanagement.exception.ApiException;
import com.example.eventmanagement.exception.DatabaseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;

final class McpResultFactory {

    private final ObjectMapper objectMapper;

    McpResultFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    CallToolResult success(Object value) {
        Object structured = Map.of("result", value);
        return CallToolResult.builder()
                .addTextContent(toJson(structured))
                .structuredContent(structured)
                .isError(false)
                .build();
    }

    CallToolResult deleted(String entity, Long id) {
        return success(Map.of("deleted", true, "entity", entity, "id", id));
    }

    CallToolResult failure(RuntimeException exception) {
        String errorCode = "INTERNAL_ERROR";
        String message = "Unexpected server error";
        if (exception instanceof ApiException) {
            ApiException apiException = (ApiException) exception;
            errorCode = apiException.getErrorCode();
            message = apiException.getMessage();
        } else if (exception instanceof IllegalArgumentException) {
            errorCode = "INVALID_ARGUMENT";
            message = exception.getMessage();
        } else if (exception instanceof DatabaseException) {
            errorCode = "DATABASE_ERROR";
            message = exception.getMessage();
        }
        Map<String, Object> error = Map.of("errorCode", errorCode, "message", message);
        return CallToolResult.builder()
                .addTextContent(toJson(error))
                .structuredContent(error)
                .isError(true)
                .build();
    }

    ReadResourceResult resource(String uri, String mimeType, Object value) {
        return new ReadResourceResult(List.of(new TextResourceContents(uri, mimeType, toJson(value))));
    }

    ReadResourceResult resourceFailure(String uri, RuntimeException exception) {
        CallToolResult failure = failure(exception);
        String text = ((TextContent) failure.content().get(0)).text();
        return new ReadResourceResult(List.of(new TextResourceContents(uri, "application/json", text)));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize MCP response", e);
        }
    }
}
