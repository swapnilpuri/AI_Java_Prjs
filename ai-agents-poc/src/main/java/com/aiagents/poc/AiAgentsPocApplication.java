package com.aiagents.poc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Agentic AI POC with Spring Boot
 *
 * Demonstrates key Agentic AI patterns:
 *  1. ReAct (Reasoning + Acting) - iterative think → act → observe loop
 *  2. Tool Use / Function Calling - agents calling external tools
 *  3. Planning & Task Decomposition - breaking complex tasks into subtasks
 *  4. Multi-Agent Orchestration - routing to specialist agents
 *  5. Memory Management - short-term conversation + working memory
 *  6. Reflection - agent self-evaluates and refines output
 */
@SpringBootApplication
public class AiAgentsPocApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiAgentsPocApplication.class, args);
        System.out.println("""

                ╔══════════════════════════════════════════════════════════╗
                ║          AI Agents POC - Spring Boot Started             ║
                ║                                                          ║
                ║  Endpoints:                                              ║
                ║    POST /api/agents/react       - ReAct Agent            ║
                ║    POST /api/agents/plan        - Planner Agent          ║
                ║    POST /api/agents/orchestrate - Multi-Agent            ║
                ║    GET  /api/agents/memory/{id} - View Session Memory    ║
                ║    POST /api/agents/demo        - Run Demo Scenarios     ║
                ║                                                          ║
                ║  Docs: http://localhost:8080/actuator/info               ║
                ╚══════════════════════════════════════════════════════════╝
                """);
    }
}
