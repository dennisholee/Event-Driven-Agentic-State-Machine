package com.edasm.reasoning.adapter;

import com.edasm.reasoning.model.LLMRequest;
import com.edasm.reasoning.model.LLMResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Map;

@Component
public class WebhookLLMProviderAdapter implements LLMProviderAdapter {

    private static final Logger log = LoggerFactory.getLogger(WebhookLLMProviderAdapter.class);

    private final WebClient webClient;
    private final String webhookUrl;
    private final String providerName;
    private final int priority;
    private final long timeoutMs;

    public WebhookLLMProviderAdapter(
            @Value("${edasm.reasoning.provider.webhook.url:}") String webhookUrl,
            @Value("${edasm.reasoning.provider.webhook.name:webhook-provider}") String providerName,
            @Value("${edasm.reasoning.provider.webhook.priority:10}") int priority,
            @Value("${edasm.reasoning.provider.webhook.timeout-ms:30000}") long timeoutMs) {
        this.webhookUrl = webhookUrl;
        this.providerName = providerName;
        this.priority = priority;
        this.timeoutMs = timeoutMs;
        this.webClient = WebClient.builder().build();
    }

    @Override
    public LLMResponse invoke(LLMRequest request) {
        log.info("Invoking webhook LLM provider [{}] for sessionId={}", providerName, request.getSessionId());
        if (webhookUrl == null || webhookUrl.isBlank()) {
            LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), false);
            response.setErrorMessage("Webhook URL not configured");
            response.setModelProvider(providerName);
            return response;
        }

        try {
            Map<String, Object> body = Map.of(
                    "sessionId", request.getSessionId(),
                    "correlationId", request.getCorrelationId(),
                    "tenantId", request.getTenantId(),
                    "systemPrompt", request.getSystemPrompt(),
                    "userPrompt", request.getUserPrompt(),
                    "assembledContext", request.getAssembledContext()
            );

            String rawResponse = webClient.post()
                    .uri(webhookUrl)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .block();

            LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), true);
            response.setRawContent(rawResponse);
            response.setModelProvider(providerName);
            response.setPromptTokens(estimateTokens(request));
            response.setCompletionTokens(estimateTokens(rawResponse));
            response.setTotalTokens(response.getPromptTokens() + response.getCompletionTokens());
            return response;

        } catch (Exception e) {
            log.error("Webhook LLM invocation failed for sessionId={}: {}", request.getSessionId(), e.getMessage());
            LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), false);
            response.setErrorMessage("Webhook invocation failed: " + e.getMessage());
            response.setModelProvider(providerName);
            return response;
        }
    }

    @Override
    public LLMResponse invokeWithFallback(LLMRequest request) {
        return invoke(request);
    }

    @Override
    public String getProviderName() { return providerName; }

    @Override
    public boolean isAvailable() {
        return webhookUrl != null && !webhookUrl.isBlank();
    }

    @Override
    public int getPriority() { return priority; }

    private long estimateTokens(String text) {
        if (text == null) return 0;
        return (long) Math.ceil(text.length() / 4.0);
    }

    private long estimateTokens(LLMRequest request) {
        long count = estimateTokens(request.getSystemPrompt());
        count += estimateTokens(request.getUserPrompt());
        count += estimateTokens(request.getAssembledContext());
        return count;
    }
}