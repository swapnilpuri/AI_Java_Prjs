package com.aiagents.poc.tool;

import com.aiagents.poc.model.ChatRequest;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for all tools available to agents.
 *
 * Builds tool definitions in OpenAI format:
 * {
 *   "type": "function",
 *   "function": {
 *     "name": "calculator",
 *     "description": "...",
 *     "parameters": { ... JSON Schema ... }
 *   }
 * }
 *
 * Note: OpenAI uses "parameters" key; Anthropic used "input_schema".
 * The JSON Schema content itself is identical.
 */
@Component
public class ToolRegistry {

    private final Map<String, Tool> tools = new ConcurrentHashMap<>();

    public ToolRegistry(List<Tool> toolList) {
        toolList.forEach(t -> tools.put(t.getName(), t));
        System.out.println("[ToolRegistry] Registered tools: " + tools.keySet());
    }

    /** Build OpenAI-format tool definitions to include in each ChatRequest. */
    public List<ChatRequest.ToolDefinition> buildToolDefinitions() {
        return tools.values().stream()
                .map(t -> ChatRequest.ToolDefinition.builder()
                        .name(t.getName())
                        .description(t.getDescription())
                        .parameters(t.getInputSchema())   // same JSON Schema, different key name
                        .build())
                .toList();
    }

    /**
     * Execute a tool by name with the given arguments.
     * Called by agents after parsing the tool_calls from the response.
     */
    public String execute(String toolName, Map<String, Object> input) {
        Tool tool = tools.get(toolName);
        if (tool == null) {
            return "Error: Tool '" + toolName + "' not found. Available: " + tools.keySet();
        }
        try {
            System.out.printf("[ToolRegistry] Executing tool='%s' input=%s%n", toolName, input);
            String result = tool.execute(input);
            System.out.printf("[ToolRegistry] Tool='%s' result=%s%n", toolName, result);
            return result;
        } catch (Exception ex) {
            return "Error executing tool '" + toolName + "': " + ex.getMessage();
        }
    }

    public Collection<Tool> getAllTools() { return tools.values(); }
    public boolean hasTool(String name)   { return tools.containsKey(name); }
}
