package com.aiagents.poc.agent;

import com.aiagents.poc.memory.ConversationMemory;
import com.aiagents.poc.model.AgentRequest;
import com.aiagents.poc.model.AgentResponse;
import com.aiagents.poc.service.OpenAiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrator Agent using the OpenAI Chat Completions API.
 *
 * Pattern: MULTI-AGENT ORCHESTRATION (Router pattern)
 */
@Service
public class OrchestratorAgent {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorAgent.class);

    private static final String ROUTER_SYSTEM = """
            You are a task router for an AI agent system. Your ONLY job is to classify
            a user task into one of these categories:

            REACT   - Simple questions, single-topic lookups, calculations, weather checks,
                      code reviews of short snippets, tasks requiring 1-3 tool calls.

            PLANNER - Complex multi-step tasks, comparative research, report generation,
                      tasks requiring 4+ steps or combining multiple information sources.

            Respond with EXACTLY one word: either REACT or PLANNER
            Do not add any other text.
            """;

    private static final String PRE_PROCESS_SYSTEM = """
            You are preprocessing a user task before routing it to a specialist agent.
            Rewrite the task to be more specific, clear, and actionable.
            Preserve the user's intent but make implicit requirements explicit.
            Respond with ONLY the improved task description.
            """;

    private final OpenAiService    openAiService;
    private final ReactAgent       reactAgent;
    private final PlannerAgent     plannerAgent;
    private final ConversationMemory memory;

    public OrchestratorAgent(OpenAiService openAiService,
                             ReactAgent reactAgent,
                             PlannerAgent plannerAgent,
                             ConversationMemory memory) {
        this.openAiService = openAiService;
        this.reactAgent    = reactAgent;
        this.plannerAgent  = plannerAgent;
        this.memory        = memory;
    }

    public AgentResponse execute(AgentRequest request) {
        String sessionId = (request.getSessionId() != null && !request.getSessionId().isBlank())
                ? request.getSessionId() : ConversationMemory.newSessionId();
        List<AgentResponse.ExecutionStep> trace = new ArrayList<>();
        int llmCalls = 0;

        log.info("[Orchestrator] Starting – sessionId={} task={}", sessionId, request.getTask());

        try {
            // ── Step 1: Pre-process ────────────────────────────────────────
            String clarifiedTask = openAiService.simpleChat(PRE_PROCESS_SYSTEM, request.getTask());
            llmCalls++;

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(1).stepType("THINK")
                    .description("Pre-processed task: " + clarifiedTask)
                    .build());

            // ── Step 2: Route ──────────────────────────────────────────────
            String agentType = openAiService.simpleChat(ROUTER_SYSTEM, clarifiedTask).trim().toUpperCase();
            llmCalls++;
            if (!agentType.equals("PLANNER")) agentType = "REACT";

            log.info("[Orchestrator] Routing to: {}", agentType);

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(2).stepType("ROUTE")
                    .description("Routed to: " + agentType
                            + " (classified as "
                            + ("PLANNER".equals(agentType) ? "multi-step complex" : "single-step direct")
                            + ")")
                    .build());

            // ── Step 3: Execute via specialist ─────────────────────────────
            AgentRequest subRequest = new AgentRequest();
            subRequest.setTask(clarifiedTask);
            subRequest.setSessionId(sessionId);
            subRequest.setContext(request.getContext());

            AgentResponse specialistResult = "PLANNER".equals(agentType)
                    ? plannerAgent.execute(subRequest)
                    : reactAgent.execute(subRequest);

            llmCalls += specialistResult.getLlmCallCount();
            trace.addAll(numberSteps(specialistResult.getExecutionTrace(), trace.size()));

            trace.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(trace.size() + 1).stepType("REFLECT")
                    .description("Orchestration complete. Specialist: " + agentType
                            + " | LLM calls: " + llmCalls)
                    .build());

            return AgentResponse.builder()
                    .agentType("OrchestratorAgent → " + specialistResult.getAgentType())
                    .sessionId(sessionId)
                    .task(request.getTask())
                    .result(specialistResult.getResult())
                    .success(specialistResult.isSuccess())
                    .error(specialistResult.getError())
                    .executionTrace(trace)
                    .totalTokensUsed(specialistResult.getTotalTokensUsed())
                    .llmCallCount(llmCalls)
                    .completedAt(Instant.now())
                    .build();

        } catch (Exception ex) {
            log.error("[Orchestrator] Error", ex);
            return AgentResponse.builder()
                    .agentType("OrchestratorAgent")
                    .sessionId(sessionId)
                    .task(request.getTask())
                    .success(false)
                    .error(ex.getMessage())
                    .executionTrace(trace)
                    .completedAt(Instant.now())
                    .build();
        }
    }

    private List<AgentResponse.ExecutionStep> numberSteps(
            List<AgentResponse.ExecutionStep> steps, int offset) {
        if (steps == null) return List.of();
        List<AgentResponse.ExecutionStep> result = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            AgentResponse.ExecutionStep s = steps.get(i);
            result.add(AgentResponse.ExecutionStep.builder()
                    .stepNumber(offset + i + 1).stepType(s.getStepType())
                    .description(s.getDescription()).toolName(s.getToolName())
                    .toolInput(s.getToolInput()).toolOutput(s.getToolOutput())
                    .tokensUsed(s.getTokensUsed()).build());
        }
        return result;
    }
}
