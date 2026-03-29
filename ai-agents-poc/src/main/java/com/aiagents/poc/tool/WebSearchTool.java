package com.aiagents.poc.tool;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tool: web_search  (MOCK implementation for POC)
 *
 * In production this would call a real search API (Brave, Serper, Tavily…).
 * For this POC it returns realistic-looking canned results so you can observe
 * the full ReAct loop without needing live credentials.
 *
 * Pattern highlight: the agent doesn't know this is mocked – it reasons over
 * the returned text exactly as it would over real search results.
 */
@Component
public class WebSearchTool implements Tool {

    @Override
    public String getName() { return "web_search"; }

    @Override
    public String getDescription() {
        return "Search the web for current information, facts, news, or documentation. "
                + "Use this when you need information you don't already know or that may "
                + "have changed recently. Returns a list of relevant excerpts.";
    }

    @Override
    public Map<String, Object> getInputSchema() {
        Map<String, Object> queryProp = new LinkedHashMap<>();
        queryProp.put("type", "string");
        queryProp.put("description", "The search query");

        Map<String, Object> maxResultsProp = new LinkedHashMap<>();
        maxResultsProp.put("type", "integer");
        maxResultsProp.put("description", "Number of results to return (1-5, default 3)");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("query", queryProp);
        properties.put("max_results", maxResultsProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("query"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> input) {
        String query = (String) input.get("query");
        int maxResults = input.containsKey("max_results")
                ? ((Number) input.get("max_results")).intValue() : 3;

        // --- MOCK results keyed by topic ---
        if (query.toLowerCase().contains("spring boot")) {
            return mockResult(query, List.of(
                "Spring Boot 3.2 introduces virtual threads (Project Loom) support, "
                + "delivering significant throughput improvements for I/O-bound workloads.",
                "Spring AI 1.0 provides first-class integration with LLM providers including "
                + "Anthropic Claude, OpenAI, and Mistral through a unified API.",
                "Spring Boot auto-configuration reduces boilerplate by automatically "
                + "configuring beans based on classpath and application properties."
            ), maxResults);
        }

        if (query.toLowerCase().contains("agentic") || query.toLowerCase().contains("ai agent")) {
            return mockResult(query, List.of(
                "Agentic AI refers to AI systems that autonomously plan, decide, and act "
                + "to achieve goals over multiple steps, often using tools and memory.",
                "The ReAct pattern (Reasoning + Acting) is the most widely used pattern for "
                + "LLM agents, alternating between thinking and tool execution.",
                "Multi-agent systems show 40% improvement in complex task completion vs single "
                + "agents by specialising different agents for different sub-tasks.",
                "Key challenges in agentic AI: grounding, hallucination, infinite loops, "
                + "and safe tool use – especially for destructive actions."
            ), maxResults);
        }

        if (query.toLowerCase().contains("java") || query.toLowerCase().contains("jdk")) {
            return mockResult(query, List.of(
                "Java 21 (LTS) introduced virtual threads, pattern matching for switch, "
                + "and sequenced collections as major language features.",
                "Java 23 brings unnamed classes and instance main methods, making Java "
                + "friendlier for beginners while keeping enterprise features.",
                "GraalVM native image compilation reduces Spring Boot startup time from "
                + "seconds to milliseconds, improving cold-start performance."
            ), maxResults);
        }

        // Default generic response
        return mockResult(query, List.of(
            "Search result 1 for '" + query + "': General information about the topic...",
            "Search result 2 for '" + query + "': Additional context and details...",
            "Search result 3 for '" + query + "': Related concepts and examples..."
        ), maxResults);
    }

    private String mockResult(String query, List<String> results, int max) {
        StringBuilder sb = new StringBuilder();
        sb.append("[MOCK] Web search results for: \"").append(query).append("\"\n\n");
        int limit = Math.min(max, results.size());
        for (int i = 0; i < limit; i++) {
            sb.append((i + 1)).append(". ").append(results.get(i)).append("\n\n");
        }
        return sb.toString().trim();
    }
}
