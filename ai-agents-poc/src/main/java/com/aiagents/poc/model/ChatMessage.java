package com.aiagents.poc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Represents a single message in an OpenAI chat conversation.
 *
 * OpenAI role values:
 *  - "system"    – instructions / persona (prepended once, not visible to user)
 *  - "user"      – human turn
 *  - "assistant" – model turn (may include tool_calls)
 *  - "tool"      – result returned after a tool call
 *
 * Key difference from Anthropic:
 *  - System prompt is a regular message (role=system), NOT a separate API field
 *  - Tool results are standalone "tool" role messages, NOT nested inside a user message
 *  - Tool call arguments arrive as a JSON *string* (not an object)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatMessage {

    private String role;
    private String content;

    /** Present on assistant messages when the model requests tool calls. */
    @JsonProperty("tool_calls")
    private List<ToolCall> toolCalls;

    /**
     * Present on "tool" role messages – links result back to the specific tool_call id.
     * Required by OpenAI to match each result to its request.
     */
    @JsonProperty("tool_call_id")
    private String toolCallId;

    // ── Getters ───────────────────────────────────────────────────────────────
    public String           getRole()        { return role; }
    public String           getContent()     { return content; }
    public List<ToolCall>   getToolCalls()   { return toolCalls; }
    public String           getToolCallId()  { return toolCallId; }

    // ── Factories ─────────────────────────────────────────────────────────────

    /** System prompt – sent once at the start of every request. */
    public static ChatMessage system(String content) {
        ChatMessage m = new ChatMessage();
        m.role    = "system";
        m.content = content;
        return m;
    }

    /** Standard user turn. */
    public static ChatMessage user(String content) {
        ChatMessage m = new ChatMessage();
        m.role    = "user";
        m.content = content;
        return m;
    }

    /** Plain assistant text turn (no tool calls). */
    public static ChatMessage assistant(String content) {
        ChatMessage m = new ChatMessage();
        m.role    = "assistant";
        m.content = content;
        return m;
    }

    /**
     * Assistant turn that contains tool call requests.
     * content is null when the assistant only wants to call tools.
     */
    public static ChatMessage assistantWithToolCalls(List<ToolCall> toolCalls) {
        ChatMessage m = new ChatMessage();
        m.role      = "assistant";
        m.toolCalls = toolCalls;
        return m;
    }

    /**
     * Tool result message – one per tool call.
     * @param toolCallId  the id from the original ToolCall (required by OpenAI)
     * @param result      string output of the tool execution
     */
    public static ChatMessage toolResult(String toolCallId, String result) {
        ChatMessage m = new ChatMessage();
        m.role       = "tool";
        m.toolCallId = toolCallId;
        m.content    = result;
        return m;
    }

    // ── Inner type: ToolCall ──────────────────────────────────────────────────

    /**
     * Represents a single tool call request made by the assistant.
     * The function.arguments field is a JSON-encoded *string*, not an object.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ToolCall {

        private String id;    // unique ID, e.g. "call_abc123"
        private String type;  // always "function"
        private FunctionCall function;

        public String       getId()      { return id; }
        public String       getType()    { return type; }
        public FunctionCall getFunction(){ return function; }

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class FunctionCall {
            private String name;
            private String arguments;   // ← JSON string, must be parsed with ObjectMapper

            public String getName()      { return name; }
            public String getArguments() { return arguments; }
        }
    }
}
