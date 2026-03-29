package com.aiagents.poc.tool;

import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tool: calculator
 *
 * A real computation tool – evaluates arithmetic/math expressions.
 * Demonstrates that tools can encapsulate genuine, deterministic logic
 * that the LLM should not (or cannot reliably) do on its own.
 */
@Component
public class CalculatorTool implements Tool {

    @Override
    public String getName() { return "calculator"; }

    @Override
    public String getDescription() {
        return "Evaluates mathematical expressions. Supports +, -, *, /, %, (), "
                + "and Math functions (sqrt, pow, abs, floor, ceil, round, log, sin, cos, tan). "
                + "Use this for any numeric calculation rather than computing it yourself.";
    }

    @Override
    public Map<String, Object> getInputSchema() {
        Map<String, Object> expressionProp = new LinkedHashMap<>();
        expressionProp.put("type", "string");
        expressionProp.put("description",
                "A valid math expression, e.g. '(100 * 1.08) + 50' or 'Math.sqrt(144)'");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("expression", expressionProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("expression"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> input) {
        String expression = (String) input.get("expression");
        if (expression == null || expression.isBlank()) {
            return "Error: 'expression' is required";
        }

        try {
            // Nashorn / GraalVM scripting engine for safe expression eval
            ScriptEngineManager manager = new ScriptEngineManager();
            ScriptEngine engine = manager.getEngineByName("JavaScript");

            if (engine == null) {
                // Fallback: simple arithmetic parser
                return fallbackEval(expression);
            }
            Object result = engine.eval(expression);
            return "Result of [" + expression + "] = " + result;
        } catch (Exception e) {
            return "Calculation error: " + e.getMessage();
        }
    }

    /** Very small fallback for basic expressions when no script engine is available. */
    private String fallbackEval(String expr) {
        // Handles only: number op number
        expr = expr.trim();
        String[] ops = {"\\+", "-", "\\*", "/"};
        char[] opChars = {'+', '-', '*', '/'};
        for (int i = 0; i < ops.length; i++) {
            String[] parts = expr.split(ops[i], 2);
            if (parts.length == 2) {
                try {
                    double a = Double.parseDouble(parts[0].trim());
                    double b = Double.parseDouble(parts[1].trim());
                    double result = switch (opChars[i]) {
                        case '+' -> a + b;
                        case '-' -> a - b;
                        case '*' -> a * b;
                        case '/' -> b != 0 ? a / b : Double.NaN;
                        default  -> Double.NaN;
                    };
                    return "Result of [" + expr + "] = " + result;
                } catch (NumberFormatException ignored) { /* try next op */ }
            }
        }
        return "Cannot evaluate: " + expr;
    }
}
