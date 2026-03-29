package com.aiagents.poc.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * HTTP response from all agent endpoints.
 * Exposes the final answer plus a full execution trace for learning.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentResponse {

    private String agentType;
    private String sessionId;
    private String task;
    private String result;
    private boolean success;
    private String error;
    private List<ExecutionStep> executionTrace;
    private int totalTokensUsed;
    private int llmCallCount;
    private Instant completedAt;

    // ── Getters ──────────────────────────────────────────────────────────────
    public String getAgentType()                        { return agentType; }
    public String getSessionId()                        { return sessionId; }
    public String getTask()                             { return task; }
    public String getResult()                           { return result; }
    public boolean isSuccess()                          { return success; }
    public String getError()                            { return error; }
    public List<ExecutionStep> getExecutionTrace()      { return executionTrace; }
    public int getTotalTokensUsed()                     { return totalTokensUsed; }
    public int getLlmCallCount()                        { return llmCallCount; }
    public Instant getCompletedAt()                     { return completedAt; }

    // ── Builder ───────────────────────────────────────────────────────────────
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private final AgentResponse r = new AgentResponse();

        public Builder agentType(String v)               { r.agentType = v;       return this; }
        public Builder sessionId(String v)               { r.sessionId = v;       return this; }
        public Builder task(String v)                    { r.task = v;            return this; }
        public Builder result(String v)                  { r.result = v;          return this; }
        public Builder success(boolean v)                { r.success = v;         return this; }
        public Builder error(String v)                   { r.error = v;           return this; }
        public Builder executionTrace(List<ExecutionStep> v) { r.executionTrace = v; return this; }
        public Builder totalTokensUsed(int v)            { r.totalTokensUsed = v; return this; }
        public Builder llmCallCount(int v)               { r.llmCallCount = v;    return this; }
        public Builder completedAt(Instant v)            { r.completedAt = v;     return this; }
        public AgentResponse build()                     { return r; }
    }

    // ── Inner type ────────────────────────────────────────────────────────────
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExecutionStep {
        private int stepNumber;
        private String stepType;
        private String description;
        private String toolName;
        private Object toolInput;
        private String toolOutput;
        private int tokensUsed;

        public int    getStepNumber()   { return stepNumber; }
        public String getStepType()     { return stepType; }
        public String getDescription()  { return description; }
        public String getToolName()     { return toolName; }
        public Object getToolInput()    { return toolInput; }
        public String getToolOutput()   { return toolOutput; }
        public int    getTokensUsed()   { return tokensUsed; }

        public static StepBuilder builder() { return new StepBuilder(); }

        public static final class StepBuilder {
            private final ExecutionStep s = new ExecutionStep();

            public StepBuilder stepNumber(int v)    { s.stepNumber = v;   return this; }
            public StepBuilder stepType(String v)   { s.stepType = v;     return this; }
            public StepBuilder description(String v){ s.description = v;  return this; }
            public StepBuilder toolName(String v)   { s.toolName = v;     return this; }
            public StepBuilder toolInput(Object v)  { s.toolInput = v;    return this; }
            public StepBuilder toolOutput(String v) { s.toolOutput = v;   return this; }
            public StepBuilder tokensUsed(int v)    { s.tokensUsed = v;   return this; }
            public ExecutionStep build()             { return s; }
        }
    }
}
