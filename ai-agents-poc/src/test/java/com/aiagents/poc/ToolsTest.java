package com.aiagents.poc;

import com.aiagents.poc.tool.CalculatorTool;
import com.aiagents.poc.tool.CodeReviewTool;
import com.aiagents.poc.tool.WeatherTool;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for tools — no Anthropic API key needed, no Spring context.
 * Run with: mvn test
 */
class ToolsTest {

    // ── CalculatorTool ────────────────────────────────────────────────────────

    @Test
    void calculator_addition() {
        CalculatorTool tool = new CalculatorTool();
        String result = tool.execute(Map.of("expression", "10 + 5"));
        assertThat(result).contains("15");
    }

    @Test
    void calculator_percentage() {
        CalculatorTool tool = new CalculatorTool();
        String result = tool.execute(Map.of("expression", "85 * 0.20"));
        assertThat(result).contains("17");
    }

    @Test
    void calculator_missing_expression() {
        CalculatorTool tool = new CalculatorTool();
        String result = tool.execute(Map.of());
        assertThat(result).containsIgnoringCase("required");
    }

    // ── WeatherTool ───────────────────────────────────────────────────────────

    @Test
    void weather_returns_data_for_city() {
        WeatherTool tool = new WeatherTool();
        String result = tool.execute(Map.of("city", "London", "units", "celsius"));
        assertThat(result).contains("London").contains("°C").contains("Forecast");
    }

    @Test
    void weather_fahrenheit_conversion() {
        WeatherTool tool = new WeatherTool();
        String result = tool.execute(Map.of("city", "New York", "units", "fahrenheit"));
        assertThat(result).contains("°F");
    }

    // ── CodeReviewTool ────────────────────────────────────────────────────────

    @Test
    void code_review_detects_hardcoded_secret() {
        CodeReviewTool tool = new CodeReviewTool();
        String result = tool.execute(Map.of(
                "code", "String password = \"mySecret123\";",
                "language", "java"
        ));
        assertThat(result).containsIgnoringCase("hardcoded").containsIgnoringCase("HIGH");
    }

    @Test
    void code_review_detects_sysout() {
        CodeReviewTool tool = new CodeReviewTool();
        String result = tool.execute(Map.of(
                "code", "System.out.println(\"debug\");",
                "language", "java"
        ));
        assertThat(result).containsIgnoringCase("logger");
    }

    @Test
    void code_review_clean_code() {
        CodeReviewTool tool = new CodeReviewTool();
        String result = tool.execute(Map.of(
                "code", "public int add(int a, int b) { return a + b; }",
                "language", "java"
        ));
        assertThat(result).containsIgnoringCase("no issues");
    }
}
