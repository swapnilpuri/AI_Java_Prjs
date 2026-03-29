# Agentic AI Patterns: Reference Guide

> Patterns implemented in this project — with motivation, structure, trade-offs, and code pointers.

---

## What Makes AI "Agentic"?

A **traditional LLM call** is stateless: you send a prompt, get a response, done.

An **agent** goes further:
- Maintains **state** across multiple steps
- Takes **actions** (tool calls, web searches, code execution)
- **Loops** until a goal is achieved, not just until tokens run out
- Can **plan**, **reflect**, and **self-correct**

The key insight: *an agent uses the LLM as a reasoning engine inside a larger control flow, not as the entire system.*

---

## Pattern 1: Tool Use / Function Calling

### What it is
The model can request execution of external functions instead of just generating text. You define available tools; the model decides when and how to call them.

### Why it matters
- Grounds the model in real-world data (prevents hallucination)
- Extends capability: math, search, DB queries, API calls
- Makes the model's reasoning verifiable and traceable

### How it works (Anthropic API)

```
1. You send:  messages + tools list (name, description, JSON schema)
2. Claude responds with stop_reason="tool_use" and tool_use content blocks
3. You execute the tool locally
4. You send back tool_result blocks
5. Claude incorporates results and continues reasoning
```

### Code in this project
- [`Tool.java`](../src/main/java/com/aiagents/poc/tool/Tool.java) — interface
- [`ToolRegistry.java`](../src/main/java/com/aiagents/poc/tool/ToolRegistry.java) — registry + dispatcher
- [`CalculatorTool.java`](../src/main/java/com/aiagents/poc/tool/CalculatorTool.java) — real computation
- [`WebSearchTool.java`](../src/main/java/com/aiagents/poc/tool/WebSearchTool.java) — information retrieval (mock)

### Sequence Diagram

```
Agent                  Claude API             Tool
  │                        │                   │
  │──── sendMessage ───────►│                   │
  │     (messages+tools)    │                   │
  │                        │                   │
  │◄─── stop_reason:        │                   │
  │     "tool_use"          │                   │
  │     tool_use block      │                   │
  │                        │                   │
  │─────────────────────────────── execute ────►│
  │◄─────────────────────────────── result ─────│
  │                        │                   │
  │──── sendMessage ───────►│                   │
  │     (tool_result)       │                   │
  │                        │                   │
  │◄─── stop_reason:        │                   │
  │     "end_turn"          │                   │
  │     final answer        │                   │
```

### Best practices
- Write tool descriptions as if explaining to a smart intern: *when* to use it, *what it does*, *what it returns*
- Keep tool names snake_case and unambiguous
- Validate inputs before calling; return structured error messages on failure
- Tools should be **idempotent** where possible

---

## Pattern 2: ReAct (Reasoning + Acting)

### What it is
An agent loop that alternates between *reasoning* (thinking out loud) and *acting* (calling tools), observing results before reasoning again. Proposed by Yao et al. (2022).

### Why it matters
- Forces the model to reason *before* acting (reduces hasty tool calls)
- Observation of tool results updates the model's reasoning state
- Produces an interpretable chain-of-thought that can be audited

### The loop

```
Task → [THINK → ACT → OBSERVE] × N → Final Answer

THINK:   "I need the current temperature in Tokyo. I should use get_weather."
ACT:     tool_use { name: "get_weather", input: { city: "Tokyo" } }
OBSERVE: "Sunny, 22°C, humidity 60%"
THINK:   "I now have the weather. I can answer the question."
ANSWER:  "The current temperature in Tokyo is 22°C under sunny skies."
```

### Termination condition
The loop ends when Claude responds with `stop_reason = "end_turn"` — meaning it has enough information and doesn't need another tool call.

### Code in this project
- [`ReactAgent.java`](../src/main/java/com/aiagents/poc/agent/ReactAgent.java) — full implementation

### Key implementation detail
```java
// Every tool call requires adding TWO messages to the conversation:
// 1. The assistant's response containing the tool_use block
messages.add(ClaudeMessage.assistantWithBlocks(toContentBlocks(response)));
// 2. The user's message containing the tool_result block(s)
messages.add(ClaudeMessage.userWithToolResults(toolResults));
```

### Failure modes
| Problem | Solution |
|---------|----------|
| Infinite loop | Set `max-iterations` guard (default 10) |
| Tool always called | Check system prompt — ensure model knows when NOT to use tools |
| Reasoning ignores tool results | Verify tool_result blocks are correctly structured |

---

## Pattern 3: Planning & Task Decomposition

### What it is
Before executing, the agent asks the LLM to produce an explicit plan (ordered list of subtasks), then executes each subtask independently, and finally synthesises results.

### Why it matters
- Complex tasks are too long for a single ReAct loop
- Planning exposes the agent's strategy (human oversight)
- Subtask isolation means one failure doesn't poison all results
- Different subtasks can use different tools/contexts

### The four phases

```
┌─────────┐   ┌───────────┐   ┌─────────────┐   ┌──────────┐
│  PLAN   │──►│  EXECUTE  │──►│  SYNTHESISE │──►│  REFLECT │
│         │   │           │   │             │   │          │
│Decompose│   │ Run each  │   │ Merge all   │   │ Critique │
│into N   │   │ subtask   │   │ subtask     │   │ and self-│
│subtasks │   │ (ReactAgt)│   │ results     │   │ correct  │
└─────────┘   └───────────┘   └─────────────┘   └──────────┘
```

### Code in this project
- [`PlannerAgent.java`](../src/main/java/com/aiagents/poc/agent/PlannerAgent.java) — full implementation

### Plan prompt pattern
The planning prompt forces a numbered list:
```
"Respond ONLY with a numbered list of subtasks, one per line:
 1. <subtask>
 2. <subtask>"
```
This makes the plan easily parseable programmatically.

### Reflection pattern
After synthesis, the agent uses a second prompt to critique its own output:
```
"If the answer is complete and correct, say 'The answer looks good.'
 Otherwise provide a corrected or improved version."
```
This is a simple **self-correction loop** that catches omissions without full re-execution.

---

## Pattern 4: Multi-Agent Orchestration

### What it is
A supervisor agent (orchestrator) decomposes work and routes subtasks to specialist agents, then aggregates results. Each specialist is optimised for a specific domain.

### Why it matters
- **Specialisation**: each agent has a focused system prompt and tool set
- **Scalability**: add new specialists without changing the orchestrator
- **Separation of concerns**: routing logic is separate from execution logic
- **Parallel execution**: subtasks can run concurrently (shown conceptually)

### Topologies

```
SEQUENTIAL (this POC):
  Orchestrator → Agent A → Agent B → result

PARALLEL (future extension):
  Orchestrator ──► Agent A ─┐
                ──► Agent B ─┼──► Aggregator → result
                ──► Agent C ─┘

HIERARCHICAL (enterprise):
  Orchestrator → Sub-Orchestrator A → Agent A1, A2
               → Sub-Orchestrator B → Agent B1, B2
```

### Code in this project
- [`OrchestratorAgent.java`](../src/main/java/com/aiagents/poc/agent/OrchestratorAgent.java) — router + delegator

### Router pattern
The orchestrator uses a dedicated classification prompt:
```
"Respond with EXACTLY one word: either REACT or PLANNER"
```
Constraining the output to one token makes routing deterministic and fast.

---

## Pattern 5: Memory Management

### What it is
Agents persist state across turns and between agent calls using multiple memory tiers.

### Memory tiers used in this POC

| Tier | Implementation | Scope | What's stored |
|------|---------------|-------|---------------|
| **Context window** | Messages list fed to Claude | Single API call | Everything the model "sees" now |
| **Conversation history** | `ConversationMemory.sessions` | Session | Message history (sliding window of 50) |
| **Working memory** | `ConversationMemory.workingMemory` | Session | Agent scratchpad (plan, intermediate results) |

### Advanced memory tiers (not in POC, extension ideas)

| Tier | Technology | Scope | What's stored |
|------|-----------|-------|---------------|
| **Semantic memory** | Vector DB (pgvector, Qdrant) | Cross-session | Embedded knowledge, past summaries |
| **Episodic memory** | RDBMS | Cross-session | Past tasks, outcomes, feedback |
| **Entity memory** | Graph DB | Cross-session | User preferences, domain entities |

### Code in this project
- [`ConversationMemory.java`](../src/main/java/com/aiagents/poc/memory/ConversationMemory.java) — implementation

### Sliding window pattern
When history exceeds `max-messages`:
```java
while (history.size() > maxMessages) {
    history.remove(0);  // drop oldest message
}
```
The system prompt is always sent fresh, so important context survives.

---

## Pattern 6: Reflection / Self-Correction

### What it is
After producing an answer, the agent asks itself (or a separate LLM call) to critique and improve the output.

### Why it matters
- Catches logical errors the first pass missed
- Identifies missing information
- Improves output quality without human intervention

### Code in this project
Used in [`PlannerAgent.java`](../src/main/java/com/aiagents/poc/agent/PlannerAgent.java) Phase 4:
```java
String reflection = anthropicService.simpleChat(REFLECTOR_SYSTEM, synthesis);
// If reflection says "looks good" → keep original
// Otherwise → use the improved version
String finalAnswer = reflection.toLowerCase().contains("looks good") ? synthesis : reflection;
```

### When to use
- After complex synthesis tasks
- When accuracy is critical
- When tasks have clear success criteria the model can verify

### Trade-off
Each reflection = 1 extra LLM call. Only use when quality > speed.

---

## Pattern 7: Guardrails & Safety

### What it is
Constraints built into the agent to prevent runaway execution, bad outputs, or unsafe actions.

### Patterns used in this POC

| Guardrail | Implementation |
|-----------|---------------|
| Max iteration limit | `agents.react.max-iterations=10` config |
| Tool error handling | `ToolRegistry.execute()` wraps in try/catch |
| Input validation | Jakarta `@Valid` on `AgentRequest` |
| Structured error response | `AgentResponse.success=false` + `error` field |

### Patterns NOT in POC (extend for production)

| Guardrail | How to implement |
|-----------|-----------------|
| Rate limiting | Spring's `@RateLimiter` or API gateway |
| Input content filter | Pre-check user input against banned patterns |
| Output content filter | Post-process agent output before returning |
| Human-in-the-loop | Pause on destructive tool calls and require approval |
| Sandboxed code execution | Run code interpreter tools in a container |

---

## Summary: When to Use Which Pattern

```
Is the task answerable in one step?
  YES → Use ReactAgent (single ReAct cycle, maybe 1-2 tool calls)
  NO  →
    Is the task clearly multi-step with dependencies?
      YES → Use PlannerAgent (explicit plan + sequential execution)
      NO  → Use OrchestratorAgent (it decides for you)

Do you need results from multiple sources?
  YES → PlannerAgent or custom parallel multi-agent

Is the task critical / high-stakes?
  YES → Add Reflection phase

Do you need continuity across user messages?
  YES → Provide and reuse sessionId for ConversationMemory
```

---

## Glossary

| Term | Definition |
|------|-----------|
| **Agent** | AI system that autonomously takes multi-step actions to achieve a goal |
| **Tool / Function** | External capability the LLM can request; executed by your code |
| **ReAct** | Reason-Act-Observe loop for iterative problem-solving |
| **Orchestrator** | Agent that routes tasks to specialist sub-agents |
| **Reflection** | Agent self-critiquing its own output to improve quality |
| **stop_reason** | `end_turn` = done; `tool_use` = wants to call a tool |
| **tool_use block** | JSON block Claude emits when requesting a tool call |
| **tool_result block** | JSON block you send back with the tool's output |
| **Working memory** | Short-lived scratchpad for one agent execution session |
| **Semantic memory** | Long-term knowledge stored as vector embeddings |
| **Token** | ~0.75 words; the unit of LLM input/output cost |
