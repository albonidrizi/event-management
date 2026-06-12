package com.example.eventmanagement.mcp;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

final class McpArguments {

    private final ObjectMapper objectMapper;

    McpArguments(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    <T> T convert(Map<String, Object> arguments, Class<T> type) {
        return objectMapper.convertValue(arguments, type);
    }

    Long requiredLong(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(name + " is required and must be an integer");
        }
        return ((Number) value).longValue();
    }

    Long optionalLong(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
        return ((Number) value).longValue();
    }

    int integer(Map<String, Object> arguments, String name, int defaultValue) {
        Object value = arguments.get(name);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
        return ((Number) value).intValue();
    }

    String optionalString(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(name + " must be a string");
        }
        return (String) value;
    }

    List<Long> requiredLongList(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        if (!(value instanceof List<?>)) {
            throw new IllegalArgumentException(name + " is required and must be an array of integers");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (!(item instanceof Number)) {
                throw new IllegalArgumentException(name + " must contain only integers");
            }
            result.add(((Number) item).longValue());
        }
        return result;
    }
}
