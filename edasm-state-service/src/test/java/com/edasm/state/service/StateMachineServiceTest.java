package com.edasm.state.service;

import com.edasm.common.exception.InvalidStateTransitionException;
import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.state.config.EdasmTopicsProperties;
import com.edasm.state.model.SessionState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StateMachineServiceTest {

    private StateMachineService stateMachineService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        KafkaTemplate<String, Object> kafkaTemplate = (KafkaTemplate<String, Object>)
                org.mockito.Mockito.mock(KafkaTemplate.class);
        EdasmTopicsProperties topicsProps = new EdasmTopicsProperties();
        java.util.Map<String, String> names = new java.util.HashMap<>();
        names.put("state-transitions", "edasm.state.transitions");
        topicsProps.setNames(names);
        stateMachineService = new StateMachineService(kafkaTemplate, topicsProps);
    }

    @Test
    void shouldCreateSessionInReceivedState() {
        SessionState state = stateMachineService.transition("session-1", "RECEIVED", 0, "event-1");
        assertEquals("session-1", state.getSessionId());
        assertEquals("RECEIVED", state.getCurrentState());
        assertEquals(1L, state.getStateVersion());
    }

    @Test
    void shouldTransitionThroughValidStates() {
        stateMachineService.transition("session-1", "RECEIVED", 0, "event-1");
        SessionState state = stateMachineService.transition("session-1", "ROUTED", 1, "event-2");
        assertEquals("ROUTED", state.getCurrentState());
        assertEquals(2L, state.getStateVersion());
        state = stateMachineService.transition("session-1", "CONTEXT_BUILT", 2, "event-3");
        assertEquals("CONTEXT_BUILT", state.getCurrentState());
        assertEquals(3L, state.getStateVersion());
        state = stateMachineService.transition("session-1", "REASONING", 3, "event-4");
        assertEquals("REASONING", state.getCurrentState());
        assertEquals(4L, state.getStateVersion());
    }

    @Test
    void shouldRejectInvalidTransition() {
        stateMachineService.transition("session-1", "RECEIVED", 0, "event-1");
        assertThrows(InvalidStateTransitionException.class, () ->
                stateMachineService.transition("session-1", "REASONING", 1, "event-2"));
    }

    @Test
    void shouldRejectStaleVersion() {
        stateMachineService.transition("session-1", "RECEIVED", 0, "event-1");
        stateMachineService.transition("session-1", "ROUTED", 1, "event-2");
        assertThrows(InvalidStateTransitionException.class, () ->
                stateMachineService.transition("session-1", "CONTEXT_BUILT", 1, "event-3"));
    }

    @Test
    void shouldRejectInitialStateOtherThanReceived() {
        assertThrows(InvalidStateTransitionException.class, () ->
                stateMachineService.transition("session-2", "REASONING", 0, "event-1"));
    }

    @Test
    void shouldProcessFullEventFlow() {
        CanonicalEventEnvelope event1 = createEvent("session-1", "user.message.received");
        CanonicalEventEnvelope event2 = createEvent("session-1", "event.routed");
        CanonicalEventEnvelope event3 = createEvent("session-1", "context.built");
        SessionState state1 = stateMachineService.processEvent(event1);
        assertEquals("RECEIVED", state1.getCurrentState());
        assertEquals(1L, state1.getStateVersion());
        SessionState state2 = stateMachineService.processEvent(event2);
        assertEquals("ROUTED", state2.getCurrentState());
        assertEquals(2L, state2.getStateVersion());
        SessionState state3 = stateMachineService.processEvent(event3);
        assertEquals("CONTEXT_BUILT", state3.getCurrentState());
        assertEquals(3L, state3.getStateVersion());
    }

    @Test
    void shouldMaintainMonotonicVersion() {
        stateMachineService.transition("session-1", "RECEIVED", 0, "event-1");
        SessionState state = stateMachineService.transition("session-1", "ROUTED", 1, "event-2");
        assertEquals(2L, state.getStateVersion());
    }

    private CanonicalEventEnvelope createEvent(String sessionId, String eventType) {
        return CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .sessionId(sessionId)
                .tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .build();
    }
}