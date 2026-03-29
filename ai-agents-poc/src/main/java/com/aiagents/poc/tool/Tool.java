package com.aiagents.poc.tool;

import java.util.Map;

/**
 * Contract for every tool that an agent can invoke.
 *
 * Pattern: TOOL USE / FUNCTION CALLING
 * ─────────────────────────────────────────────────────────────────────────────
 * Tools extend the LLM's capability beyond text generation.
 * The model decides *when* to call a tool and *what arguments* to pass;
 * our code executes the tool and feeds the result back to the model.
 *
 * Typical tool categories:
 *   - Information retrieval  (search, database, API lookup)
 *   - Computation            (calculator, code interpreter)
 *   - State mutation         (create ticket, send email, update DB)
 *   - Environment sensing    (current time, weather, file system)
 */
public interface Tool {

    /** Unique name – must match exactly what Claude receives in its tool list */
    String getName();

    /** Human-readable description – this is what Claude reads to decide when to use the tool */
    String getDescription();

    /**
     * JSON Schema (as a Java Map) for the tool's input parameters.
     * Claude uses this schema to construct valid arguments.
     *
     * Example:
     * {
     *   "type": "object",
     *   "properties": {
     *     "query": {"type": "string", "description": "Search query"}
     *   },
     *   "required": ["query"]
     * }
     */
    Map<String, Object> getInputSchema();

    /**
     * Execute the tool with the arguments Claude chose.
     *
     * @param input  Map of parameter-name → value (matches inputSchema properties)
     * @return String result that will be returned to Claude as a tool_result
     */
    String execute(Map<String, Object> input);
}
