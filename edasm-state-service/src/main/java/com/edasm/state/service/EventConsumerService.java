package com.edasm.state.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.state.model.SessionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class EventConsumerService {

    private static final Logger log = LoggerFactory.getLogger(EventConsumerService.class);

    private final StateMachineService stateMachineService;

    public EventConsumerService(StateMachineService stateMachineService) {
        this.stateMachineService = stateMachineService;
    }

    @KafkaListener(topics = "#{@edasmTopicsProperties.getIngressEventsTopic()}",
                   groupId = "edasm-state-service",
                   containerFactory = "kafkaListenerContainerFactory")
    public void consumeEvent(CanonicalEventEnvelope envelope) {
        log.info("Consuming event eventId={} sessionId={} type={}",
                envelope.getEventId(), envelope.getSessionId(), envelope.getEventType());
        try {
            SessionState newState = stateMachineService.processEvent(envelope);
            log.info("State transition complete sessionId={} state={} version={}",
                    newState.getSessionId(), newState.getCurrentState(), newState.getStateVersion());
        } catch (Exception e) {
            log.error("Failed to process event eventId={} sessionId={}: {}",
                    envelope.getEventId(), envelope.getSessionId(), e.getMessage());
        }
    }
}