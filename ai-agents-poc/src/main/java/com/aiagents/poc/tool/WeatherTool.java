package com.aiagents.poc.tool;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tool: get_weather  (MOCK implementation for POC)
 *
 * Simulates a weather API.  Illustrates how agents can call external services
 * to retrieve real-world data that the LLM cannot know on its own.
 */
@Component
public class WeatherTool implements Tool {

    private static final Random RNG = new Random(42);

    @Override
    public String getName() { return "get_weather"; }

    @Override
    public String getDescription() {
        return "Get current weather conditions and 3-day forecast for any city. "
                + "Use this when the user asks about weather, temperature, or climate in a specific location.";
    }

    @Override
    public Map<String, Object> getInputSchema() {
        Map<String, Object> cityProp = new LinkedHashMap<>();
        cityProp.put("type", "string");
        cityProp.put("description", "City name, e.g. 'London', 'New York', 'Tokyo'");

        Map<String, Object> unitsProp = new LinkedHashMap<>();
        unitsProp.put("type", "string");
        unitsProp.put("enum", List.of("celsius", "fahrenheit"));
        unitsProp.put("description", "Temperature unit (default: celsius)");

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("city", cityProp);
        props.put("units", unitsProp);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.of("city"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> input) {
        String city   = (String) input.getOrDefault("city", "Unknown");
        String units  = (String) input.getOrDefault("units", "celsius");
        String symbol = "celsius".equals(units) ? "°C" : "°F";

        // Deterministic mock based on city hash
        int base = Math.abs(city.hashCode() % 25) + 5;
        if ("fahrenheit".equals(units)) base = (int)(base * 9.0 / 5 + 32);

        String[] conditions = {"Sunny", "Partly Cloudy", "Overcast", "Light Rain", "Clear"};
        String condition = conditions[Math.abs(city.hashCode()) % conditions.length];
        int humidity = 40 + (Math.abs(city.hashCode()) % 50);
        int wind     = 5  + (Math.abs(city.hashCode()) % 30);

        return String.format("""
                [MOCK] Weather for %s:
                  Current: %s, %d%s
                  Humidity: %d%%  |  Wind: %d km/h

                  3-Day Forecast:
                    Day 1: %s, High %d%s / Low %d%s
                    Day 2: %s, High %d%s / Low %d%s
                    Day 3: Sunny, High %d%s / Low %d%s
                """,
                city, condition, base, symbol, humidity, wind,
                conditions[(Math.abs(city.hashCode()) + 1) % conditions.length], base + 2, symbol, base - 4, symbol,
                conditions[(Math.abs(city.hashCode()) + 2) % conditions.length], base + 1, symbol, base - 3, symbol,
                base + 3, symbol, base - 2, symbol
        );
    }
}
