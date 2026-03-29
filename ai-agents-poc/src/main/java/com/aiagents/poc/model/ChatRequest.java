package com.aiagents.poc.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Request payload for the OpenAI Chat Completions API.
 * POST https://api.openai.com/v1/chat/completions
 *
 * Key differences from Anthropic:
 *  - No separate "system" field – system prompt is the first message with role="system"
 *  - Tool definitions wrap in {"type":"function","function":{...}} with "parameters" key
 *  - tool_choice: "auto" | "none" | {"type":"function","function":{"name":"..."}}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChatRequest {

    private String model;
    private List<ChatMessage> messages;

    @JsonProperty("max_tokens")
    private Integer maxTokens;

    private Double temperature;

    /** Tool definitions to expose to the model. */
    private List<ToolDefinition> tools;

    /**
     * Controls when the model calls tools:
     *  - "auto"  – model decides
     *  - "none"  – never call tools
     *  - {"type":"function","function":{"name":"X"}} – force specific tool
     */
    @JsonProperty("tool_choice")
    private Object toolChoice;

    // ── Getters & setters ─────────────────────────────────────────────────────
    public String             getModel()       { return model; }
    public void               setModel(String v){ this.model = v; }

    public List<ChatMessage>  getMessages()    { return messages; }
    public void setMessages(List<ChatMessage> v){ this.messages = v; }

    public Integer getMaxTokens()              { return maxTokens; }
    public void    setMaxTokens(Integer v)     { this.maxTokens = v; }

    public Double  getTemperature()            { return temperature; }
    public void    setTemperature(Double v)    { this.temperature = v; }

    public List<ToolDefinition> getTools()     { return tools; }
    public void setTools(List<ToolDefinition> v){ this.tools = v; }

    public Object  getToolChoice()             { return toolChoice; }
    public void    setToolChoice(Object v)     { this.toolChoice = v; }

    // ── Builder ───────────────────────────────────────────────────────────────
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private final ChatRequest r = new ChatRequest();
        public Builder model(String v)                   { r.model = v;       return this; }
        public Builder messages(List<ChatMessage> v)     { r.messages = v;    return this; }
        public Builder maxTokens(Integer v)              { r.maxTokens = v;   return this; }
        public Builder temperature(Double v)             { r.temperature = v; return this; }
        public Builder tools(List<ToolDefinition> v)     { r.tools = v;       return this; }
        public Builder toolChoice(Object v)              { r.toolChoice = v;  return this; }
        public ChatRequest build()                       { return r; }
    }

    // ── Inner type: ToolDefinition ────────────────────────────────────────────

    /**
     * OpenAI tool definition format.
     *
     * Serialises as:
     * {
     *   "type": "function",
     *   "function": {
     *     "name": "calculator",
     *     "description": "...",
     *     "parameters": { ... }   ← JSON Schema (same content as Anthropic's input_schema)
     *   }
     * }
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ToolDefinition {
        private final String type = "function";
        private FunctionSchema function;

        public String         getType()     { return type; }
        public FunctionSchema getFunction() { return function; }

        public static TDBuilder builder() { return new TDBuilder(); }

        public static final class TDBuilder {
            private String name;
            private String description;
            private Map<String, Object> parameters;

            public TDBuilder name(String v)                    { this.name = v;        return this; }
            public TDBuilder description(String v)             { this.description = v; return this; }
            public TDBuilder parameters(Map<String, Object> v) { this.parameters = v;  return this; }

            public ToolDefinition build() {
                ToolDefinition td = new ToolDefinition();
                FunctionSchema fs = new FunctionSchema();
                fs.name        = this.name;
                fs.description = this.description;
                fs.parameters  = this.parameters;
                td.function    = fs;
                return td;
            }
        }

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class FunctionSchema {
            private String name;
            private String description;
            private Map<String, Object> parameters;

            public String              getName()       { return name; }
            public String              getDescription(){ return description; }
            public Map<String, Object> getParameters() { return parameters; }
        }
    }
}
