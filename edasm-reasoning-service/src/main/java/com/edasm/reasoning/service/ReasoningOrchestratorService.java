package com.edasm.reasoning.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.reasoning.adapter.LLMProviderAdapter;
import com.edasm.reasoning.config.EdasmTopicsProperties;
import com.edasm.reasoning.model.ActionIntent;
import com.edasm.reasoning.model.LLMRequest;
import com.edasm.reasoning.model.LLMResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReasoningOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(ReasoningOrchestratorService.class);

    private final List<LLMProviderAdapter> providerAdapters;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EdasmTopicsProperties topicsProperties;

    public ReasoningOrchestratorService(
            List<LLMProviderAdapter> providerAdapters,
            KafkaTemplate<String, Object> kafkaTemplate,
            EdasmTopicsProperties topicsProperties) {
        this.providerAdapters = providerAdapters;
        this.kafkaTemplate = kafkaTemplate;
        this.topicsProperties = topicsProperties;
    }

    public LLMResponse reason(CanonicalEventEnvelope contextEvent) {
        String sessionId = contextEvent.getSessionId();
        String correlationId = contextEvent.getCorrelationId() != null
                ? contextEvent.getCorrelationId() : UUID.randomUUID().toString();

        log.info("Starting reasoning for sessionId={} correlationId={}", sessionId, correlationId);

        String systemPrompt = buildSystemPrompt(contextEvent);
        String userPrompt = buildUserPrompt(contextEvent);

        LLMRequest request = new LLMRequest(
                sessionId, correlationId, contextEvent.getTenantId(),
                systemPrompt, userPrompt,
                contextEvent.getPayload() != null ? contextEvent.getPayload().toString() : null
        );
        request.setMetadata(contextEvent.getMetadata());

        LLMResponse response = invokeBestAvailableProvider(request);

        if (response.isSuccess() && response.getActionIntents() != null) {
            for (ActionIntent intent : response.getActionIntents()) {
                emitActionCommand(intent);
            }
            emitReasoningCompletedEvent(contextEvent, response);
        } else {
            log.warn("Reasoning failed for sessionId={}: {}", sessionId, response.getErrorMessage());
            emitReasoningFailedEvent(contextEvent, response);
        }

        return response;
    }

    public LLMResponse invokeBestAvailableProvider(LLMRequest request) {
        List<LLMProviderAdapter> available = providerAdapters.stream()
                .filter(LLMProviderAdapter::isAvailable)
                .sorted(Comparator.comparingInt(LLMProviderAdapter::getPriority))
                .toList();

        if (available.isEmpty()) {
            LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), false);
            response.setErrorMessage("No LLM providers available");
            log.error("No available LLM providers for sessionId={}", request.getSessionId());
            return response;
        }

        List<String> attemptedProviders = new ArrayList<>();

        for (LLMProviderAdapter provider : available) {
            try {
                log.info("Invoking LLM provider [{}] for sessionId={} (priority={})",
                        provider.getProviderName(), request.getSessionId(), provider.getPriority());
                LLMResponse response = provider.invoke(request);
                attemptedProviders.add(provider.getProviderName());

                if (response.isSuccess()) {
                    log.info("LLM provider [{}] succeeded for sessionId={}",
                            provider.getProviderName(), request.getSessionId());
                    return response;
                }

                log.warn("LLM provider [{}] returned failure for sessionId={}: {}",
                        provider.getProviderName(), request.getSessionId(), response.getErrorMessage());

            } catch (Exception e) {
                log.error("LLM provider [{}] threw exception for sessionId={}: {}",
                        provider.getProviderName(), request.getSessionId(), e.getMessage());
                attemptedProviders.add(provider.getProviderName() + "(error)");
            }
        }

        LLMResponse response = new LLMResponse(request.getSessionId(), request.getCorrelationId(), false);
        response.setErrorMessage("All providers failed. Attempted: " + String.join(", ", attemptedProviders));
        return response;
    }

    private void emitActionCommand(ActionIntent intent) {
        try {
            String topic = topicsProperties.getActionCommandsTopic();
            kafkaTemplate.send(topic, intent.getSessionId(), intent)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to emit action command actionId={}: {}",
                                    intent.getActionId(), ex.getMessage());
                        } else {
                            log.info("Emitted action command actionId={} type={} to topic={}",
                                    intent.getActionId(), intent.getActionType(), topic);
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to send action command actionId={}: {}", intent.getActionId(), e.getMessage());
        }
    }

    private void emitReasoningCompletedEvent(CanonicalEventEnvelope sourceEvent, LLMResponse response) {
        try {
            CanonicalEventEnvelope completedEvent = buildReasoningCompletedEvent(sourceEvent, response);
            String topic = topicsProperties.getReasoningResponsesTopic();
            kafkaTemplate.send(topic, completedEvent.getSessionId(), completedEvent)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to emit reasoning completed event: {}", ex.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to emit reasoning completed event: {}", e.getMessage());
        }
    }

    private void emitReasoningFailedEvent(CanonicalEventEnvelope sourceEvent, LLMResponse response) {
        try {
            CanonicalEventEnvelope failedEvent = buildReasoningFailedEvent(sourceEvent, response);
            String topic = topicsProperties.getDlqTopic();
            kafkaTemplate.send(topic, failedEvent.getSessionId(), failedEvent)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to emit reasoning failed event: {}", ex.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.error("Failed to emit reasoning failed event: {}", e.getMessage());
        }
    }

    private CanonicalEventEnvelope buildReasoningCompletedEvent(
            CanonicalEventEnvelope sourceEvent, LLMResponse response) {
        return CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("reasoning.completed")
                .sessionId(sourceEvent.getSessionId())
                .tenantId(sourceEvent.getTenantId())
                .correlationId(response.getCorrelationId())
                .causationId(sourceEvent.getEventId())
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .payload(response.getActionIntents())
                .metadata(Map.of(
                        "modelProvider", response.getModelProvider(),
                        "promptTokens", response.getPromptTokens(),
                        "completionTokens", response.getCompletionTokens(),
                        "totalTokens", response.getTotalTokens()))
                .build();
    }

    private CanonicalEventEnvelope buildReasoningFailedEvent(
            CanonicalEventEnvelope sourceEvent, LLMResponse response) {
        return CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("reasoning.failed")
                .sessionId(sourceEvent.getSessionId())
                .tenantId(sourceEvent.getTenantId())
                .correlationId(response.getCorrelationId())
                .causationId(sourceEvent.getEventId())
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .payload(Map.of("error", response.getErrorMessage()))
                .build();
    }

    private String buildSystemPrompt(CanonicalEventEnvelope event) {
        return "You are an AI assistant operating within the EDASM (Event-Driven Agentic State Machine) framework. "
                + "Respond to the user's input based on the assembled context. "
                + "Your response must include actionable intents that will be executed by the action execution service. "
                + "Classify each intent with a confidence score in [0,1]. "
                + "Session: " + event.getSessionId()
                + " | Tenant: " + event.getTenantId();
    }

    private String buildUserPrompt(CanonicalEventEnvelope event) {
        if (event.getPayload() instanceof String) {
            return (String) event.getPayload();
        }
        return event.getPayload() != null ? event.getPayload().toString() : "Process the current context";
    }
}