package com.aiagents.poc.memory;

import com.aiagents.poc.model.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-term conversation memory per session.
 *
 * Pattern: MEMORY MANAGEMENT
 * Two tiers:
 *   1. Conversation History – sliding window of ChatMessages fed to OpenAI each request
 *   2. Working Memory       – key/value scratchpad for agent state within a session
 *
 * Note: system messages are NOT stored in history – they are prepended fresh each request
 * by the agent so they always reflect the latest system prompt.
 */
@Component
public class ConversationMemory {

    @Value("${memory.max-messages-per-session:50}")
    private int maxMessages;

    private final Map<String, List<ChatMessage>> sessions        = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> workingMemory = new ConcurrentHashMap<>();
    private final Map<String, Instant> sessionTimestamps         = new ConcurrentHashMap<>();

    // ── Conversation history ─────────────────────────────────────────────────

    public void addMessage(String sessionId, ChatMessage message) {
        List<ChatMessage> history = sessions.computeIfAbsent(sessionId, k -> new ArrayList<>());
        history.add(message);
        while (history.size() > maxMessages) history.remove(0);
        sessionTimestamps.put(sessionId, Instant.now());
    }

    public List<ChatMessage> getHistory(String sessionId) {
        return new ArrayList<>(sessions.getOrDefault(sessionId, List.of()));
    }

    public int getMessageCount(String sessionId) {
        return sessions.getOrDefault(sessionId, List.of()).size();
    }

    // ── Working memory ────────────────────────────────────────────────────────

    public void remember(String sessionId, String key, Object value) {
        workingMemory.computeIfAbsent(sessionId, k -> new LinkedHashMap<>()).put(key, value);
    }

    public Object recall(String sessionId, String key) {
        return workingMemory.getOrDefault(sessionId, Map.of()).get(key);
    }

    public Map<String, Object> getAllWorkingMemory(String sessionId) {
        return Collections.unmodifiableMap(workingMemory.getOrDefault(sessionId, Map.of()));
    }

    // ── Session management ────────────────────────────────────────────────────

    public void clearSession(String sessionId) {
        sessions.remove(sessionId);
        workingMemory.remove(sessionId);
        sessionTimestamps.remove(sessionId);
    }

    public Set<String> activeSessions() {
        return Collections.unmodifiableSet(sessions.keySet());
    }

    public static String newSessionId() {
        return "sess-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
