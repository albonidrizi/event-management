package com.example.eventmanagement.mcp;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class McpSchemas {

    private McpSchemas() {
    }

    static Map<String, Object> emptyObject() {
        return object(Map.of(), List.of());
    }

    static Map<String, Object> object(Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("additionalProperties", false);
        if (!required.isEmpty()) {
            schema.put("required", required);
        }
        return schema;
    }

    static Map<String, Object> string(String description) {
        return property("string", description);
    }

    static Map<String, Object> integer(String description) {
        return property("integer", description);
    }

    static Map<String, Object> integer(String description, int minimum, int maximum) {
        Map<String, Object> schema = new LinkedHashMap<>(integer(description));
        schema.put("minimum", minimum);
        schema.put("maximum", maximum);
        return schema;
    }

    static Map<String, Object> integerArray(String description) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "array");
        schema.put("description", description);
        schema.put("items", Map.of("type", "integer"));
        return schema;
    }

    private static Map<String, Object> property(String type, String description) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", type);
        schema.put("description", description);
        return schema;
    }
}
