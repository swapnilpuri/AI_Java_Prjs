package com.aiagents.poc.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration
@ConfigurationProperties(prefix = "openai")
public class OpenAiConfig {

    private String apiKey;
    private String baseUrl;
    private String model;
    private int maxTokens;
    private int timeoutSeconds;

    // ── Getters & setters (required by @ConfigurationProperties) ─────────────
    public String getApiKey()             { return apiKey; }
    public void   setApiKey(String v)     { this.apiKey = v; }

    public String getBaseUrl()            { return baseUrl; }
    public void   setBaseUrl(String v)    { this.baseUrl = v; }

    public String getModel()              { return model; }
    public void   setModel(String v)      { this.model = v; }

    public int  getMaxTokens()            { return maxTokens; }
    public void setMaxTokens(int v)       { this.maxTokens = v; }

    public int  getTimeoutSeconds()       { return timeoutSeconds; }
    public void setTimeoutSeconds(int v)  { this.timeoutSeconds = v; }

    /**
     * Pre-configured WebClient for OpenAI API calls.
     * OpenAI uses standard Bearer token auth.
     */
    @Bean
    public WebClient openAiWebClient() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                .responseTimeout(Duration.ofSeconds(timeoutSeconds))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(timeoutSeconds, TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(10, TimeUnit.SECONDS)));

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(req -> {
            System.out.printf("[OpenAI] --> %s %s%n", req.method(), req.url());
            return Mono.just(req);
        });
    }

    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(res -> {
            System.out.printf("[OpenAI] <-- %s%n", res.statusCode());
            return Mono.just(res);
        });
    }
}
