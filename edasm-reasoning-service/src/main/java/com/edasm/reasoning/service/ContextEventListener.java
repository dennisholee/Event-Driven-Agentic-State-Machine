package com.edasm.reasoning.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.reasoning.model.LLMResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class ContextEventListener {

    private static final Logger log = LoggerFactory.getLogger(ContextEventListener.class);

    private final ReasoningOrchestratorService reasoningOrchestratorService;

    public ContextEventListener(ReasoningOrchestratorService reasoningOrchestratorService) {
        this.reasoningOrchestratorService = reasoningOrchestratorService;
    }

    @KafkaListener(
            topics = "#{@edasmTopicsProperties.getContextEventsTopic()}",
            groupId = "edasm-reasoning-service",
            containerFactory = "kafkaListenerContainerFactory")
    public void onContextEvent(CanonicalEventEnvelope event) {
        log.info("Received context event eventId={} sessionId={} type={}",
                event.getEventId(), event.getSessionId(), event.getEventType());

        try {
            LLMResponse response = reasoningOrchestratorService.reason(event);
            if (response.isSuccess()) {
                log.info("Reasoning completed for sessionId={} provider={} tokens={}",
                        event.getSessionId(), response.getModelProvider(), response.getTotalTokens());
            } else {
                log.warn("Reasoning failed for sessionId={}: {}",
                        event.getSessionId(), response.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("Critical error processing context event eventId={} sessionId={}: {}",
                    event.getEventId(), event.getSessionId(), e.getMessage(), e);
        }
    }
}