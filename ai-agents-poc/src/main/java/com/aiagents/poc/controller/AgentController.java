package com.aiagents.poc.controller;

import com.aiagents.poc.agent.OrchestratorAgent;
import com.aiagents.poc.agent.PlannerAgent;
import com.aiagents.poc.agent.ReactAgent;
import com.aiagents.poc.memory.ConversationMemory;
import com.aiagents.poc.model.AgentRequest;
import com.aiagents.poc.model.AgentResponse;
import com.aiagents.poc.tool.ToolRegistry;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API exposing all three agent types plus memory and tool inspection.
 *
 * Quick-start curl examples:
 *
 *  # ReAct – simple question with tool use
 *  curl -X POST http://localhost:8080/api/agents/react \
 *       -H "Content-Type: application/json" \
 *       -d '{"task": "What is 15% of 340, and what is the weather in Tokyo?"}'
 *
 *  # Planner – complex multi-step task
 *  curl -X POST http://localhost:8080/api/agents/plan \
 *       -H "Content-Type: application/json" \
 *       -d '{"task": "Research agentic AI patterns and write a summary report"}'
 *
 *  # Orchestrator – auto-routes to the best agent
 *  curl -X POST http://localhost:8080/api/agents/orchestrate \
 *       -H "Content-Type: application/json" \
 *       -d '{"task": "Compare Java 17 and Java 21 virtual threads feature"}'
 */
@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final ReactAgent         reactAgent;
    private final PlannerAgent       plannerAgent;
    private final OrchestratorAgent  orchestratorAgent;
    private final ConversationMemory memory;
    private final ToolRegistry       toolRegistry;

    public AgentController(ReactAgent reactAgent,
                           PlannerAgent plannerAgent,
                           OrchestratorAgent orchestratorAgent,
                           ConversationMemory memory,
                           ToolRegistry toolRegistry) {
        this.reactAgent         = reactAgent;
        this.plannerAgent       = plannerAgent;
        this.orchestratorAgent  = orchestratorAgent;
        this.memory             = memory;
        this.toolRegistry       = toolRegistry;
    }

    // ── Agent endpoints ──────────────────────────────────────────────────────

    /**
     * ReAct Agent – best for: single questions, tool lookups, calculations.
     * Pattern: iterative Reason → Act → Observe loop.
     */
    @PostMapping("/react")
    public ResponseEntity<AgentResponse> react(@Valid @RequestBody AgentRequest request) {
        return ResponseEntity.ok(reactAgent.execute(request));
    }

    /**
     * Planner Agent – best for: complex multi-step tasks, research, reports.
     * Pattern: Plan → Execute → Synthesise → Reflect.
     */
    @PostMapping("/plan")
    public ResponseEntity<AgentResponse> plan(@Valid @RequestBody AgentRequest request) {
        return ResponseEntity.ok(plannerAgent.execute(request));
    }

    /**
     * Orchestrator – auto-routes task to the best specialist agent.
     * Pattern: Router + Specialist delegation.
     */
    @PostMapping("/orchestrate")
    public ResponseEntity<AgentResponse> orchestrate(@Valid @RequestBody AgentRequest request) {
        return ResponseEntity.ok(orchestratorAgent.execute(request));
    }

    // ── Memory endpoints ─────────────────────────────────────────────────────

    /** View conversation history for a session. */
    @GetMapping("/memory/{sessionId}")
    public ResponseEntity<Map<String, Object>> getMemory(@PathVariable String sessionId) {
        return ResponseEntity.ok(Map.of(
                "sessionId",      sessionId,
                "messageCount",   memory.getMessageCount(sessionId),
                "history",        memory.getHistory(sessionId),
                "workingMemory",  memory.getAllWorkingMemory(sessionId)
        ));
    }

    /** List all active sessions. */
    @GetMapping("/memory")
    public ResponseEntity<Map<String, Object>> listSessions() {
        return ResponseEntity.ok(Map.of(
                "activeSessions", memory.activeSessions(),
                "count",          memory.activeSessions().size()
        ));
    }

    /** Clear a session's memory. */
    @DeleteMapping("/memory/{sessionId}")
    public ResponseEntity<Map<String, String>> clearMemory(@PathVariable String sessionId) {
        memory.clearSession(sessionId);
        return ResponseEntity.ok(Map.of("status", "cleared", "sessionId", sessionId));
    }

    // ── Tool inspection ──────────────────────────────────────────────────────

    /** List all registered tools available to agents. */
    @GetMapping("/tools")
    public ResponseEntity<List<Map<String, Object>>> listTools() {
        List<Map<String, Object>> tools = toolRegistry.getAllTools().stream()
                .map(t -> Map.<String, Object>of(
                        "name",        t.getName(),
                        "description", t.getDescription(),
                        "inputSchema", t.getInputSchema()
                ))
                .toList();
        return ResponseEntity.ok(tools);
    }

    // ── Demo / health ────────────────────────────────────────────────────────

    /** Quick health check – also shows available endpoints. */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status",       "UP",
                "agents",       List.of("react", "plan", "orchestrate"),
                "tools",        toolRegistry.getAllTools().stream().map(t -> t.getName()).toList(),
                "activeSessions", memory.activeSessions().size()
        ));
    }
}
