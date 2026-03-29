# High-Level Design: Agentic AI POC (Spring Boot)

## 1. Overview

This project demonstrates **Agentic AI** patterns using Spring Boot and the Anthropic Claude API.
An **agent** is an AI system that autonomously plans, decides, and acts over multiple steps to complete a goal — unlike a simple chatbot that responds to each message in isolation.

---

## 2. System Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Client (curl / Postman)                       │
└───────────────────────────┬─────────────────────────────────────────┘
                            │ HTTP POST /api/agents/{react|plan|orchestrate}
                            ▼
┌─────────────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                           │
│                                                                      │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │                    AgentController                           │   │
│  │   /react  →  ReactAgent                                     │   │
│  │   /plan   →  PlannerAgent                                   │   │
│  │   /orchestrate → OrchestratorAgent → ReactAgent/PlannerAgent│   │
│  └──────────────┬──────────────────────────────────────────────┘   │
│                 │                                                    │
│         ┌───────▼────────┐   ┌──────────────┐   ┌───────────────┐  │
│         │ AnthropicService│   │ToolRegistry  │   │ConversationMemory│ │
│         │ (WebClient)     │   │ (4 tools)    │   │(Session-based) │  │
│         └───────┬─────────┘   └──────┬───────┘   └───────────────┘  │
│                 │                    │                               │
└─────────────────┼────────────────────┼───────────────────────────────┘
                  │                    │
                  ▼                    ▼
         ┌──────────────┐    ┌──────────────────────────┐
         │ Claude API   │    │       Tools (Mock/Real)   │
         │ (Anthropic)  │    │  calculator  web_search   │
         │              │    │  get_weather code_review  │
         └──────────────┘    └──────────────────────────┘
```

### Detailed Diagrams

For a comprehensive visual reference, see the following SVG diagrams located in the `docs/` folder:

- **[Architecture Diagram](architecture-diagram.svg)** — High-level component view showing all 6 agentic patterns: Orchestrator (Router), ReAct Agent (Think → Act → Observe loop), Planner Agent (Plan → Execute → Synthesise → Reflect), Tool Registry with 4 tools, Conversation Memory (sliding window + working memory), and the OpenAI Service (LLM Gateway).

- **[Sequence Diagram](sequence-diagram.svg)** — End-to-end message flow across 7 participants (Client, Orchestrator, ReactAgent, PlannerAgent, ToolRegistry, ConversationMemory, OpenAI), covering:
  - **Section A** — Orchestrator routing: pre-process → classify → delegate
  - **Section B** — ReAct iterative loop: THINK → ACT (tool calls) → OBSERVE → repeat until final answer
  - **Section C** — Planner 4-phase flow: PLAN → EXECUTE (delegates subtasks to ReactAgent) → SYNTHESISE → REFLECT

---

## 3. Component Descriptions

### 3.1 AgentController (`/api/agents/*`)

REST layer that accepts `AgentRequest` (task + optional sessionId + context) and returns `AgentResponse` with:
- Final answer
- Full execution trace (step-by-step audit trail)
- Token usage statistics

### 3.2 Agent Layer

| Agent | Pattern | Best For |
|-------|---------|----------|
| `ReactAgent` | ReAct (Reason + Act) | Single questions, tool lookups, calculations |
| `PlannerAgent` | Plan → Execute → Synthesise → Reflect | Multi-step research, reports |
| `OrchestratorAgent` | Router + Delegation | Any task – auto-routes to the right specialist |

### 3.3 AnthropicService

Thin wrapper around the Anthropic Messages API using Spring `WebClient`.
Responsibilities:
- Sends `ClaudeRequest` (messages + tools + system prompt)
- Returns `ClaudeResponse` (content blocks + stop_reason)
- Applies config defaults (model, max_tokens, timeout)

### 3.4 ToolRegistry

Auto-discovers all `Tool` beans at startup.
Provides:
- `buildToolDefinitions()` → list sent to Claude in every request
- `execute(toolName, input)` → dispatches tool calls from Claude's responses

### 3.5 Tool Implementations

| Tool | Type | Description |
|------|------|-------------|
| `CalculatorTool` | Real | Evaluates arithmetic/math expressions via JavaScript engine |
| `WebSearchTool` | Mock | Returns realistic canned search results |
| `WeatherTool` | Mock | Returns deterministic weather data per city |
| `CodeReviewTool` | Hybrid | Rule-based static analysis on code snippets |

### 3.6 ConversationMemory

Per-session storage with two tiers:
- **Conversation History** – sliding window of messages fed to Claude (max 50)
- **Working Memory** – key/value scratchpad for agent state (plan steps, intermediate results)

---

## 4. Data Flow: ReAct Agent

```
Client Request: "What is 20% tip on a $85 restaurant bill, and what's the weather in Paris?"

Step 1: Build initial messages from memory + new user message
        messages = [history...] + [user: "What is..."]

Step 2: Send to Claude with tool definitions
        Claude Response: stop_reason="tool_use"
          → tool_use: calculator("85 * 0.20")
          → tool_use: get_weather("Paris")

Step 3: Execute tools locally
        calculator → "Result of [85 * 0.20] = 17.0"
        get_weather → "Partly Cloudy, 14°C..."

Step 4: Feed tool results back to Claude
        messages += [assistant: <tool_use blocks>]
        messages += [user: <tool_result blocks>]

Step 5: Claude responds with stop_reason="end_turn"
        "The 20% tip on $85 is $17.00. In Paris today it's..."

Step 6: Return AgentResponse with result + trace
        Save to ConversationMemory for future turns
```

---

## 5. Data Flow: Planner Agent

```
Task: "Research microservices patterns and compare with monoliths"

Phase 1 – PLAN (1 LLM call)
  Claude decomposes into subtasks:
    1. Search for microservices architecture patterns
    2. Search for monolith architecture patterns
    3. Identify comparison criteria
    4. Synthesise comparison

Phase 2 – EXECUTE each subtask via ReactAgent
  Subtask 1 → ReactAgent → web_search → "Microservices use bounded contexts..."
  Subtask 2 → ReactAgent → web_search → "Monoliths have simpler deployment..."
  Subtask 3 → ReactAgent (reasoning) → "Key criteria: scalability, complexity..."
  Subtask 4 → ReactAgent (synthesis) → "Combined comparison..."

Phase 3 – SYNTHESISE (1 LLM call)
  Merge all subtask results into coherent answer

Phase 4 – REFLECT (1 LLM call)
  Claude reviews its own answer and improves if needed

Result: Comprehensive comparison report
```

---

## 6. Data Flow: Orchestrator Agent

```
Task: "What is the capital of France and how's the weather there?"

Step 1 – PRE-PROCESS
  "Clarify task: Find the capital city of France and retrieve current weather for that city"

Step 2 – ROUTE
  Claude classifies: "REACT" (single-topic, 1-2 tool calls)

Step 3 – DELEGATE to ReactAgent
  ReactAgent executes with tool use

Step 4 – RETURN combined result
```

---

## 7. API Reference

### Request (all endpoints)
```json
{
  "task": "Your question or task",
  "sessionId": "sess-abc123",        // optional – new session if omitted
  "context": "Extra background..."   // optional
}
```

### Response
```json
{
  "agentType": "ReactAgent",
  "sessionId": "sess-abc123",
  "task": "Your question or task",
  "result": "Final answer from the agent...",
  "success": true,
  "executionTrace": [
    { "stepNumber": 1, "stepType": "THINK", "description": "..." },
    { "stepNumber": 2, "stepType": "ACT",   "toolName": "calculator", "toolInput": {...} },
    { "stepNumber": 3, "stepType": "OBSERVE","toolOutput": "Result = 17.0" }
  ],
  "totalTokensUsed": 1243,
  "llmCallCount": 2,
  "completedAt": "2026-03-29T10:00:00Z"
}
```

### Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/agents/react` | ReAct agent |
| POST | `/api/agents/plan` | Planner agent |
| POST | `/api/agents/orchestrate` | Auto-routing orchestrator |
| GET  | `/api/agents/memory/{sessionId}` | View session memory |
| GET  | `/api/agents/memory` | List active sessions |
| DELETE | `/api/agents/memory/{sessionId}` | Clear session |
| GET  | `/api/agents/tools` | List available tools |
| GET  | `/api/agents/health` | System health |

---

## 8. Configuration

```yaml
anthropic:
  api-key: ${ANTHROPIC_API_KEY}   # Set env var
  model: claude-sonnet-4-6
  max-tokens: 4096
  timeout-seconds: 60

agents:
  react.max-iterations: 10     # Safety: prevent infinite loops
  planner.max-subtasks: 5
```

---

## 9. Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| WebClient over RestTemplate | Non-blocking I/O, better timeout control, reactive-friendly |
| Tool interface + registry | Open/Closed: add new tools without changing agent code |
| Session-based memory | Supports multi-turn conversations; isolated per user |
| Execution trace in response | Full observability for debugging and learning |
| Mock tools for POC | Lets you study agent behaviour without live API keys for 3rd-party services |
| max-iterations guard | Prevents infinite ReAct loops (safety pattern) |

---

## 10. Extension Points

To extend this POC:

1. **Add a new tool** – implement `Tool` interface, annotate `@Component`, done
2. **Add a new agent** – create a `@Service`, inject `AnthropicService` + `ToolRegistry`
3. **Persist memory** – replace in-memory maps with Redis or a database
4. **Stream responses** – switch `bodyToMono` to `bodyToFlux` for SSE streaming
5. **Real web search** – replace `WebSearchTool.execute()` with a Serper/Tavily API call
6. **Vector memory** – add a vector store (pgvector, Qdrant) for long-term semantic memory
