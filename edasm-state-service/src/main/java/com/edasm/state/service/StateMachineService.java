package com.edasm.state.service;

import com.edasm.common.exception.InvalidStateTransitionException;
import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.state.config.EdasmTopicsProperties;
import com.edasm.state.model.SessionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StateMachineService {

    private static final Logger log = LoggerFactory.getLogger(StateMachineService.class);

    private final Map<String, SessionState> stateStore = new ConcurrentHashMap<>();
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EdasmTopicsProperties topicsProperties;

    public StateMachineService(KafkaTemplate<String, Object> kafkaTemplate,
                                EdasmTopicsProperties topicsProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicsProperties = topicsProperties;
    }

    private static final Map<String, Set<String>> VALID_TRANSITIONS = Map.ofEntries(
            Map.entry("RECEIVED", Set.of("ROUTED", "FAILED")),
            Map.entry("ROUTED", Set.of("CONTEXT_BUILT", "FAILED")),
            Map.entry("CONTEXT_BUILT", Set.of("REASONING", "FAILED")),
            Map.entry("REASONING", Set.of("ACTION_PENDING", "SUMMARIZED", "REFLECTING", "FAILED")),
            Map.entry("ACTION_PENDING", Set.of("ACTION_COMPLETED", "FAILED")),
            Map.entry("ACTION_COMPLETED", Set.of("REASONING", "REFLECTING", "SUMMARIZED", "FAILED")),
            Map.entry("REFLECTING", Set.of("REASONING", "CONTEXT_BUILT", "FAILED")),
            Map.entry("SUMMARIZED", Set.of("CONTEXT_BUILT", "FAILED")),
            Map.entry("FAILED", Set.of("RECEIVED", "FAILED"))
    );

    private static final String INITIAL_STATE = "RECEIVED";

    public SessionState transition(String sessionId, String targetState,
                                   long expectedVersion, String eventId) {
        SessionState current = stateStore.compute(sessionId, (key, existing) -> {
            if (existing == null) {
                if (!INITIAL_STATE.equals(targetState)) {
                    throw new InvalidStateTransitionException(sessionId, null,
                            targetState, expectedVersion, 0);
                }
                SessionState newState = new SessionState(sessionId, targetState, 1L);
                newState.setLastEventId(eventId);
                log.info("Created session sessionId={} state={} version=1", sessionId, targetState);
                publishTransitionEvent(sessionId, null, targetState, 0, 1, eventId);
                return newState;
            }
            if (existing.getStateVersion() != expectedVersion) {
                throw new InvalidStateTransitionException(sessionId, existing.getCurrentState(),
                        targetState, expectedVersion, existing.getStateVersion());
            }
            Set<String> allowed = VALID_TRANSITIONS.get(existing.getCurrentState());
            if (allowed == null || !allowed.contains(targetState)) {
                throw new InvalidStateTransitionException(sessionId, existing.getCurrentState(),
                        targetState, expectedVersion, existing.getStateVersion());
            }
            SessionState updated = new SessionState(sessionId, targetState,
                    existing.getStateVersion() + 1);
            updated.setPreviousState(existing.getCurrentState());
            updated.setCreatedAt(existing.getCreatedAt());
            updated.setLastEventId(eventId);
            log.info("Transition sessionId={} from={} to={} version={}->{}",
                    sessionId, existing.getCurrentState(), targetState,
                    existing.getStateVersion(), updated.getStateVersion());
            publishTransitionEvent(sessionId, existing.getCurrentState(), targetState,
                    existing.getStateVersion(), updated.getStateVersion(), eventId);
            return updated;
        });
        return current;
    }

    /**
     * Publish a state transition event to the state-transitions Kafka topic.
     * Per FR-008: System shall emit state transition events for lifecycle traceability.
     */
    private void publishTransitionEvent(String sessionId, String fromState, String toState,
                                         long fromVersion, long toVersion, String causationEventId) {
        try {
            CanonicalEventEnvelope transitionEvent = CanonicalEventEnvelope.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType("state.transition")
                    .sessionId(sessionId)
                    .tenantId("system")
                    .correlationId(sessionId)
                    .causationId(causationEventId)
                    .occurredAt(Instant.now())
                    .schemaVersion("1.0")
                    .payload(Map.of(
                            "fromState", fromState != null ? fromState : "",
                            "toState", toState,
                            "fromVersion", fromVersion,
                            "toVersion", toVersion
                    ))
                    .build();

            kafkaTemplate.send(topicsProperties.getStateTransitionsTopic(),
                            sessionId, transitionEvent)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish state transition event sessionId={}: {}",
                                    sessionId, ex.getMessage());
                        } else {
                            log.debug("Published state transition event sessionId={} {}->{}",
                                    sessionId, fromState, toState);
                        }
                    });
        } catch (Exception e) {
            log.error("Error publishing state transition event sessionId={}: {}",
                    sessionId, e.getMessage());
        }
    }

    public SessionState getState(String sessionId) {
        return stateStore.get(sessionId);
    }

    public SessionState processEvent(CanonicalEventEnvelope envelope) {
        String sessionId = envelope.getSessionId();
        SessionState current = stateStore.get(sessionId);
        long expectedVersion = (current != null) ? current.getStateVersion() : 0;
        String targetState = mapEventTypeToState(envelope.getEventType());
        return transition(sessionId, targetState, expectedVersion, envelope.getEventId());
    }

    private String mapEventTypeToState(String eventType) {
        return switch (eventType) {
            case "user.message.received" -> "RECEIVED";
            case "event.routed" -> "ROUTED";
            case "context.built" -> "CONTEXT_BUILT";
            case "reasoning.completed" -> "REASONING";
            case "action.pending" -> "ACTION_PENDING";
            case "action.completed" -> "ACTION_COMPLETED";
            case "reflection.triggered" -> "REFLECTING";
            case "summarization.completed" -> "SUMMARIZED";
            case "session.failed" -> "FAILED";
            default -> throw new IllegalArgumentException("Unknown event type: " + eventType);
        };
    }
}