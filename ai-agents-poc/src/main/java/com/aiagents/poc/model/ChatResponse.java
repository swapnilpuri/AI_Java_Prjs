package com.aiagents.poc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response from the OpenAI Chat Completions API.
 *
 * finish_reason values:
 *  - "stop"        – model finished naturally → this is the final answer
 *  - "tool_calls"  – model wants to call tools → agentic loop continues
 *  - "length"      – max_tokens reached
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatResponse {

    private String id;
    private String object;
    private String model;
    private List<Choice> choices;
    private Usage usage;

    public String       getId()      { return id; }
    public String       getObject()  { return object; }
    public String       getModel()   { return model; }
    public List<Choice> getChoices() { return choices; }
    public Usage        getUsage()   { return usage; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** The first (and usually only) choice. */
    public Choice getFirstChoice() {
        if (choices == null || choices.isEmpty()) return null;
        return choices.get(0);
    }

    /** Extract the text content of the first choice, or empty string. */
    public String getFirstTextContent() {
        Choice choice = getFirstChoice();
        if (choice == null || choice.getMessage() == null) return "";
        String content = choice.getMessage().getContent();
        return content != null ? content : "";
    }

    /** True when the model has requested one or more tool calls. */
    public boolean hasToolCalls() {
        Choice choice = getFirstChoice();
        if (choice == null) return false;
        return "tool_calls".equals(choice.getFinishReason());
    }

    /** Returns the tool calls from the first choice, or empty list. */
    public List<ChatMessage.ToolCall> getToolCalls() {
        Choice choice = getFirstChoice();
        if (choice == null || choice.getMessage() == null) return List.of();
        List<ChatMessage.ToolCall> calls = choice.getMessage().getToolCalls();
        return calls != null ? calls : List.of();
    }

    /** Total tokens used in this call (input + output). */
    public int getTotalTokens() {
        return usage != null ? usage.getTotalTokens() : 0;
    }

    // ── Inner types ───────────────────────────────────────────────────────────

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {
        private int index;
        private ChatMessage message;

        @JsonProperty("finish_reason")
        private String finishReason;

        public int         getIndex()       { return index; }
        public ChatMessage getMessage()     { return message; }
        public String      getFinishReason(){ return finishReason; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Usage {
        @JsonProperty("prompt_tokens")
        private int promptTokens;

        @JsonProperty("completion_tokens")
        private int completionTokens;

        @JsonProperty("total_tokens")
        private int totalTokens;

        public int getPromptTokens()     { return promptTokens; }
        public int getCompletionTokens() { return completionTokens; }
        public int getTotalTokens()      { return totalTokens; }
    }
}
