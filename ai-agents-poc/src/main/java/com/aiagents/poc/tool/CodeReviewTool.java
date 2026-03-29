package com.aiagents.poc.tool;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Tool: code_review  (MOCK – rule-based analysis for POC)
 *
 * Performs static-analysis-style checks on submitted code snippets.
 * Demonstrates a tool that does domain-specific work the LLM delegates
 * rather than performing inline.
 *
 * In production you'd call SonarQube, Checkstyle, a real AST parser, etc.
 */
@Component
public class CodeReviewTool implements Tool {

    @Override
    public String getName() { return "code_review"; }

    @Override
    public String getDescription() {
        return "Analyzes a code snippet for common issues: null safety, resource leaks, "
                + "hardcoded secrets, SQL injection patterns, and style issues. "
                + "Returns a structured report with findings and suggestions.";
    }

    @Override
    public Map<String, Object> getInputSchema() {
        Map<String, Object> codeProp = new LinkedHashMap<>();
        codeProp.put("type", "string");
        codeProp.put("description", "The code snippet to review");

        Map<String, Object> langProp = new LinkedHashMap<>();
        langProp.put("type", "string");
        langProp.put("enum", List.of("java", "python", "javascript", "typescript", "go", "other"));
        langProp.put("description", "Programming language");

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("code", codeProp);
        props.put("language", langProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.of("code", "language"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> input) {
        String code     = (String) input.getOrDefault("code", "");
        String language = (String) input.getOrDefault("language", "other");

        List<Finding> findings = new ArrayList<>();

        // ── Rule-based checks ─────────────────────────────────────────────────
        if (code.contains("password") || code.contains("secret") || code.contains("apiKey")) {
            findings.add(new Finding("HIGH", "Potential hardcoded secret",
                    "Found 'password'/'secret'/'apiKey' literal – use environment variables or a secrets manager."));
        }
        if (code.contains("System.out.println") && "java".equals(language)) {
            findings.add(new Finding("LOW", "Use a logger instead of System.out.println",
                    "Replace with SLF4J: private static final Logger log = LoggerFactory.getLogger(ClassName.class);"));
        }
        if (code.contains("catch (Exception e)") || code.contains("catch(Exception e)")) {
            findings.add(new Finding("MEDIUM", "Overly broad exception catch",
                    "Catching Exception swallows unexpected errors. Prefer specific exception types."));
        }
        if (code.contains("== null") || code.contains("!= null")) {
            findings.add(new Finding("LOW", "Consider using Optional or Objects.requireNonNull",
                    "Explicit null checks can be replaced with Optional<T> for cleaner null-safety."));
        }
        if (code.contains("\"SELECT") || code.contains("\"INSERT") || code.contains("\"UPDATE")) {
            findings.add(new Finding("HIGH", "Possible SQL injection risk",
                    "Use PreparedStatement / JPA parameterised queries instead of string concatenation."));
        }
        if (code.length() > 500) {
            findings.add(new Finding("INFO", "Long method detected",
                    "Method/snippet exceeds 30 lines. Consider extracting smaller, single-responsibility methods."));
        }

        if (findings.isEmpty()) {
            return "Code review complete for " + language + ". No issues found in snippet. Looks clean!";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Code Review Report (").append(language).append(")\n");
        sb.append("=".repeat(45)).append("\n");
        for (Finding f : findings) {
            sb.append(String.format("[%s] %s%n  → %s%n%n", f.severity, f.title, f.suggestion));
        }
        sb.append("Total findings: ").append(findings.size());
        return sb.toString();
    }

    private record Finding(String severity, String title, String suggestion) {}
}
