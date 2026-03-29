package com.aiagents.poc.service;

import com.aiagents.poc.config.OpenAiConfig;
import com.aiagents.poc.model.ChatMessage;
import com.aiagents.poc.model.ChatRequest;
import com.aiagents.poc.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.ArrayList;
import java.util.List;

/**
 * Low-level wrapper around the OpenAI Chat Completions API.
 * POST https://api.openai.com/v1/chat/completions
 */
@Service
public class OpenAiService {

    private final WebClient webClient;
    private final OpenAiConfig config;

    public OpenAiService(WebClient openAiWebClient, OpenAiConfig config) {
        this.webClient = openAiWebClient;
        this.config    = config;
    }

    /**
     * Send a chat completion request and return the response synchronously.
     */
    public ChatResponse sendMessage(ChatRequest request) {
        if (request.getModel() == null)     request.setModel(config.getModel());
        if (request.getMaxTokens() == null) request.setMaxTokens(config.getMaxTokens());

        try {
            return webClient.post()
                    .uri("/v1/chat/completions")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(ChatResponse.class)
                    .block();
        } catch (WebClientResponseException ex) {
            throw new RuntimeException(
                    "OpenAI API error " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString(), ex);
        }
    }

    /**
     * Convenience: one-shot chat with a system prompt and user message.
     * System prompt is sent as a "system" role message (OpenAI standard).
     */
    public String simpleChat(String systemPrompt, String userMessage) {
        List<ChatMessage> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(ChatMessage.system(systemPrompt));
        }
        messages.add(ChatMessage.user(userMessage));

        ChatRequest request = ChatRequest.builder()
                .model(config.getModel())
                .maxTokens(config.getMaxTokens())
                .messages(messages)
                .build();

        return sendMessage(request).getFirstTextContent();
    }
}
