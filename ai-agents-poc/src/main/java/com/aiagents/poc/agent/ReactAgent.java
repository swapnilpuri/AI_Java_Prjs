package com.aiagents.poc.agent;

import com.aiagents.poc.config.OpenAiConfig;
import com.aiagents.poc.memory.ConversationMemory;
import com.aiagents.poc.model.*;
import com.aiagents.poc.service.OpenAiService;
import com.aiagents.poc.tool.ToolRegistry;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ReAct Agent using the OpenAI Chat Completions API.
 *
 * Pattern: ReAct (REasoning + ACTing)
 * Loop: THINK → ACT (tool_calls) → OBSERVE (tool results) → … → Final Answer
 *
 * OpenAI-specific notes:
 *  1. System prompt goes as the first "system" role message (not a separate API field)
 *  2. finish_reason="tool_calls" means the model wants tools (vs Anthropic's stop_reason="tool_use")
 *  3. Tool arguments arrive as a JSON *string* – must be parsed with ObjectMapper
 *  4. Each tool result is a standalone "tool" role message (not wrapped in a user message)
 */
@Service
public class ReactAgent {

    private static final Logger log = LoggerFactory.getLogger(ReactAgent.class);

    private static final String SYSTEM_PROMPT = """
            You are a helpful AI assistant with access to tools.

            When solving problems, follow the ReAct pattern:
            1. THINK: Reason step-by-step about what information you need
            2. ACT: Call the appropriate tool to get that information
            3. OBSERVE: Analyse the tool's result
            4. Repeat until you have enough information to answer fully

            Guidelines:
            - Always use tools when you need external data or computation
            - Be explicit about your reasoning before calling tools
            - If a tool result is unexpected, reason about why and adjust
            - Give a comprehensive final answer once you have all needed information
            - Never fabricate tool results; always call the tool
            """;

    private final OpenAiService    openAiService;
    private final ToolRegistry     toolRegistry;
    private final ConversationMemory memory;
    private final OpenAiConfig     config;
    private final ObjectMapper     objectMapper;

    @Value("${agents.react.max-iterations:10}")
    private int maxIterations;

    public ReactAgent(OpenAiService openAiService,
                      ToolRegistry toolRegistry,
                      ConversationMemory memory,
                      OpenAiConfig config,
                      ObjectMapper objectMapper) {
        this.openAiService = openAiService;
        this.toolRegistry  = toolRegistry;
        this.memory        = memory;
        this.config        = config;
        this.objectMapper  = objectMapper;
    }

    public AgentResponse execute(AgentRequest request) {
        String sessionId = resolveSessionId(request);
        List<AgentResponse.ExecutionStep> trace = new ArrayList<>();
        int llmCalls    = 0;
        int totalTokens = 0;

        log.info("[ReactAgent] Starting – sessionId={} task={}", sessionId, request.getTask());

        // ── Build messages: system + history + current user turn ──────────────
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(buildSystemPrompt(request)));  // OpenAI: system as first message
        messages.addAll(memory.getHistory(sessionId));
        messages.add(ChatMessage.user(request.getTask()));

        try {
            for (int iteration = 1; iteration <= maxIterations; iteration++) {
                log.debug("[ReactAgent] Iteration {}/{}", iteration, maxIterations);

                // ── Send to OpenAI ────────────────────────────────────────────
                ChatRequest chatRequest = ChatRequest.builder()
                        .messages(messages)
                        .tools(toolRegistry.buildToolDefinitions())
                        .toolChoice("auto")
                        .temperature(0.7)
                        .build();

                ChatResponse response = openAiService.sendMessage(chatRequest);
                llmCalls++;
                totalTokens += response.getTotalTokens();

                ChatMessage assistantMessage = response.getFirstChoice().getMessage();

                // ── Check finish_reason ───────────────────────────────────────
                if (!response.hasToolCalls()) {
                    // FINAL ANSWER – finish_reason="stop"
                    String answer = response.getFirstTextContent();
                    log.info("[ReactAgent] Final answer after {} iterations", iteration);

                    trace.add(AgentResponse.ExecutionStep.builder()
                            .stepNumber(trace.size() + 1)
                            .stepType("THINK")
                            .description("Final answer produced after reasoning through the problem.")
                            .build());

                    memory.addMessage(sessionId, ChatMessage.user(request.getTask()));
                    memory.addMessage(sessionId, ChatMessage.assistant(answer));

                    return AgentResponse.builder()
                            .agentType("ReactAgent (OpenAI)")
                            .sessionId(sessionId)
                            .task(request.getTask())
                            .result(answer)
                            .success(true)
                            .executionTrace(trace)
                            .totalTokensUsed(totalTokens)
                            .llmCallCount(llmCalls)
                            .completedAt(Instant.now())
                            .build();
                }

                // ── Execute tool calls (ACT + OBSERVE phases) ─────────────────
                // Add the assistant's tool_calls message to history
                messages.add(ChatMessage.assistantWithToolCalls(response.getToolCalls()));

                for (ChatMessage.ToolCall toolCall : response.getToolCalls()) {
                    String toolName = toolCall.getFunction().getName();
                    Map<String, Object> toolInput = parseArguments(toolCall.getFunction().getArguments());

                    // ACT
                    trace.add(AgentResponse.ExecutionStep.builder()
                            .stepNumber(trace.size() + 1)
                            .stepType("ACT")
                            .description("Calling tool: " + toolName)
                            .toolName(toolName)
                            .toolInput(toolInput)
                            .build());

                    String toolResult = toolRegistry.execute(toolName, toolInput);

                    // OBSERVE
                    trace.add(AgentResponse.ExecutionStep.builder()
                            .stepNumber(trace.size() + 1)
                            .stepType("OBSERVE")
                            .description("Received result from: " + toolName)
                            .toolName(toolName)
                            .toolOutput(toolResult.length() > 300
                                    ? toolResult.substring(0, 300) + "…" : toolResult)
                            .build());

                    // OpenAI: each tool result is its own "tool" role message
                    messages.add(ChatMessage.toolResult(toolCall.getId(), toolResult));
                }
            }

            return AgentResponse.builder()
                    .agentType("ReactAgent (OpenAI)")
                    .sessionId(sessionId)
                    .task(request.getTask())
                    .result("Max iterations (" + maxIterations + ") reached without a final answer.")
                    .success(false)
                    .error("max_iterations_exceeded")
                    .executionTrace(trace)
                    .totalTokensUsed(totalTokens)
                    .llmCallCount(llmCalls)
                    .completedAt(Instant.now())
                    .build();

        } catch (Exception ex) {
            log.error("[ReactAgent] Error", ex);
            return AgentResponse.builder()
                    .agentType("ReactAgent (OpenAI)")
                    .sessionId(sessionId)
                    .task(request.getTask())
                    .success(false)
                    .error(ex.getMessage())
                    .executionTrace(trace)
                    .totalTokensUsed(totalTokens)
                    .llmCallCount(llmCalls)
                    .completedAt(Instant.now())
                    .build();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String resolveSessionId(AgentRequest request) {
        return (request.getSessionId() != null && !request.getSessionId().isBlank())
                ? request.getSessionId()
                : ConversationMemory.newSessionId();
    }

    private String buildSystemPrompt(AgentRequest request) {
        if (request.getContext() != null && !request.getContext().isBlank()) {
            return SYSTEM_PROMPT + "\n\nAdditional context:\n" + request.getContext();
        }
        return SYSTEM_PROMPT;
    }

    /**
     * Parse the tool arguments JSON string into a Map.
     * OpenAI returns arguments as a JSON-encoded string, e.g.:
     *   "{\"expression\": \"85 * 0.20\"}"
     * which must be deserialised before passing to the tool.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseArguments(String argumentsJson) {
        if (argumentsJson == null || argumentsJson.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(argumentsJson, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("[ReactAgent] Failed to parse tool arguments: {}", argumentsJson);
            return Map.of();
        }
    }
}
