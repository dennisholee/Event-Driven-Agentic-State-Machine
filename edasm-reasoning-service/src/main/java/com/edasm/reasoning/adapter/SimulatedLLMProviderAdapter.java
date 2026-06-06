package com.edasm.reasoning.adapter;

import com.edasm.reasoning.model.ActionIntent;
import com.edasm.reasoning.model.LLMRequest;
import com.edasm.reasoning.model.LLMResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SimulatedLLMProviderAdapter implements LLMProviderAdapter {

    private static final Logger log = LoggerFactory.getLogger(SimulatedLLMProviderAdapter.class);

    private final String providerName;
    private final int priority;
    private final boolean enabled;

    public SimulatedLLMProviderAdapter(
            @Value("${edasm.reasoning.provider.simulated.name:simulated}") String providerName,
            @Value("${edasm.reasoning.provider.simulated.priority:100}") int priority,
            @Value("${edasm.reasoning.provider.simulated.enabled:true}") boolean enabled) {
        this.providerName = providerName;
        this.priority = priority;
        this.enabled = enabled;
    }

    @Override
    public LLMResponse invoke(LLMRequest request) {
        log.info("Simulated LLM invocation for sessionId={} correlationId={}",
                request.getSessionId(), request.getCorrelationId());

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        String simulatedContent = buildSimulatedResponse(request);
        List<ActionIntent> intents = extractActionIntents(request, simulatedContent);

        LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), true);
        response.setRawContent(simulatedContent);
        response.setActionIntents(intents);
        response.setModelProvider(providerName);
        response.setPromptTokens(estimateTokens(request));
        response.setCompletionTokens(estimateTokens(simulatedContent));
        response.setTotalTokens(response.getPromptTokens() + response.getCompletionTokens());
        return response;
    }

    @Override
    public LLMResponse invokeWithFallback(LLMRequest request) {
        return invoke(request);
    }

    @Override
    public String getProviderName() { return providerName; }

    @Override
    public boolean isAvailable() { return enabled; }

    @Override
    public int getPriority() { return priority; }

    private String buildSimulatedResponse(LLMRequest request) {
        return "Simulated response for sessionId=" + request.getSessionId()
                + "\nContext: " + (request.getAssembledContext() != null
                        ? request.getAssembledContext().substring(0, Math.min(100, request.getAssembledContext().length()))
                        : "none")
                + "\nAction: reply_to_user\nParameters: text=\"Simulated reply\"";
    }

    private List<ActionIntent> extractActionIntents(LLMRequest request, String rawContent) {
        ActionIntent intent = new ActionIntent(
                "sim-" + java.util.UUID.randomUUID().toString().substring(0, 8),
                "reply_to_user",
                request.getSessionId(),
                request.getCorrelationId(),
                request.getTenantId(),
                Map.of("text", "Simulated response to: " + request.getUserPrompt()),
                0.85,
                "Simulated reasoning based on assembled context"
        );
        return List.of(intent);
    }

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