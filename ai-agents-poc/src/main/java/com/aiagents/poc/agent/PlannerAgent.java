package com.aiagents.poc.agent;

import com.aiagents.poc.memory.ConversationMemory;
import com.aiagents.poc.model.AgentRequest;
import com.aiagents.poc.model.AgentResponse;
import com.aiagents.poc.model.ChatMessage;
import com.aiagents.poc.service.OpenAiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Planner Agent using the OpenAI Chat Completions API.
 *
 * Pattern: PLANNING & TASK DECOMPOSITION
 * Phase 1 – PLAN: decompose task into ordered subtasks
 * Phase 2 – EXECUTE: run each subtask via ReactAgent
 * Phase 3 – SYNTHESISE: merge results into one answer
 * Phase 4 – REFLECT: self-critique and improve if needed
 */
@Service
public class PlannerAgent {

    private static final Logger log = LoggerFactory.getLogger(PlannerAgent.class);

    private static final String PLANNER_SYSTEM = """
            You are a strategic task planner. When given a complex task:

            1. Identify 2-5 clear, concrete subtasks needed to complete it
            2. Order them logically (dependencies first)
            3. Make each subtask independently executable

            Respond ONLY with a numbered list of subtasks, one per line:
            1. <subtask description>
            2. <subtask description>
            ...

            Do not add any other text – just the numbered list.
            """;

    private static final String EXECUTOR_SYSTEM = """
            You are executing step %d of a multi-step plan to accomplish: "%s"

            Previous steps completed:
            %s

            Your job: complete ONLY the current subtask below. Be concise and factual.
            Do not re-do previous steps. Use tools if needed.
            """;

    private static final String SYNTHESISER_SYSTEM = """
            You are synthesising results from a multi-step task.
            Original task: "%s"

            Below are the results of each subtask. Combine them into a single,
            coherent, well-structured final answer. Remove duplication.
            """;

    private static final String REFLECTOR_SYSTEM = """
            Review this answer to the task: "%s"

            Answer:
            %s

            Identify any gaps, errors, or areas needing improvement.
            If the answer is complete and correct, say "The answer looks good."
            Otherwise provide a corrected or improved version.
            """;

    private final OpenAiService    openAiService;
    private final ReactAgent       reactAgent;
    private final ConversationMemory memory;

    @Value("${agents.planner.max-subtasks:5}")
    private int maxSubtasks;

    public PlannerAgent(OpenAiService openAiService,
                        ReactAgent reactAgent,
                        ConversationMemory memory) {
        this.openAiService = openAiService;
        this.reactAgent    = reactAgent;
        this.memory        = memory;
    }

    public AgentResponse execute(AgentRequest request) {
        String sessionId = (request.getSessionId() != null && !request.getSessionId().isBlank())
                ? request.getSessionId() : ConversationMemory.newSessionId();
        List<AgentResponse.ExecutionStep> trace = new ArrayList<>();
        int llmCalls    = 0;
        int totalTokens = 0;

        log.info("[PlannerAgent] Starting – sessionId={} task={}", sessionId, request.getTask());

        try {
            // ── Phase 1: PLAN ──────────────────────────────────────────────
            String planText = openAiService.simpleChat(PLANNER_SYSTEM, request.getTask());
            llmCalls++;
            List<String> subtasks = parsePlan(planText);
            log.info("[PlannerAgent] Plan: {} subtasks", subtasks.size());

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(1)
                    .stepType("PLAN")
                    .description("Decomposed into " + subtasks.size() + " subtasks:\n"
                            + String.join("\n", subtasks))
                    .build());

            memory.remember(sessionId, "plan", subtasks);

            // ── Phase 2: EXECUTE subtasks ──────────────────────────────────
            StringBuilder previousResults = new StringBuilder();

            for (int i = 0; i < subtasks.size(); i++) {
                String subtask = subtasks.get(i);
                String executorPrompt = String.format(EXECUTOR_SYSTEM,
                        i + 1, request.getTask(),
                        previousResults.isEmpty() ? "None yet." : previousResults.toString());

                AgentRequest subRequest = new AgentRequest();
                subRequest.setTask(subtask);
                subRequest.setSessionId(sessionId + "-sub-" + (i + 1));
                subRequest.setContext(executorPrompt);

                AgentResponse subResult = reactAgent.execute(subRequest);
                llmCalls    += subResult.getLlmCallCount();
                totalTokens += subResult.getTotalTokensUsed();

                String result = subResult.isSuccess() ? subResult.getResult()
                        : "Step failed: " + subResult.getError();
                previousResults.append("Step ").append(i + 1).append(": ").append(subtask)
                        .append("\nResult: ").append(result).append("\n\n");

                trace.add(AgentResponse.ExecutionStep.builder()
                        .stepNumber(trace.size() + 1)
                        .stepType("ACT")
                        .description("Subtask " + (i + 1) + ": " + subtask)
                        .toolOutput(result.length() > 400 ? result.substring(0, 400) + "…" : result)
                        .build());
            }

            // ── Phase 3: SYNTHESISE ────────────────────────────────────────
            String synthesisPrompt = "Subtask results:\n\n" + previousResults;
            String synthesis = openAiService.simpleChat(
                    String.format(SYNTHESISER_SYSTEM, request.getTask()), synthesisPrompt);
            llmCalls++;

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(trace.size() + 1)
                    .stepType("PLAN")
                    .description("Synthesised all subtask results into unified answer")
                    .build());

            // ── Phase 4: REFLECT ───────────────────────────────────────────
            String reflection = openAiService.simpleChat(
                    String.format(REFLECTOR_SYSTEM, request.getTask(), synthesis), "Review the answer.");
            llmCalls++;

            String finalAnswer = reflection.toLowerCase().contains("looks good") ? synthesis : reflection;

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(trace.size() + 1)
                    .stepType("REFLECT")
                    .description(reflection.toLowerCase().contains("looks good")
                            ? "Answer is complete and correct"
                            : "Reflection improved the answer")
                    .build());

            memory.addMessage(sessionId, ChatMessage.user(request.getTask()));
            memory.addMessage(sessionId, ChatMessage.assistant(finalAnswer));

            return AgentResponse.builder()
                    .agentType("PlannerAgent (OpenAI)")
                    .sessionId(sessionId)
                    .task(request.getTask())
                    .result(finalAnswer)
                    .success(true)
                    .executionTrace(trace)
                    .totalTokensUsed(totalTokens)
                    .llmCallCount(llmCalls)
                    .completedAt(Instant.now())
                    .build();

        } catch (Exception ex) {
            log.error("[PlannerAgent] Error", ex);
            return AgentResponse.builder()
                    .agentType("PlannerAgent (OpenAI)")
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

    private List<String> parsePlan(String planText) {
        return Arrays.stream(planText.split("\n"))
                .map(String::trim)
                .filter(line -> line.matches("^\\d+\\..*"))
                .map(line -> line.replaceFirst("^\\d+\\.\\s*", ""))
                .limit(maxSubtasks)
                .toList();
    }
}
