package com.edasm.reasoning.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.reasoning.adapter.LLMProviderAdapter;
import com.edasm.reasoning.adapter.SimulatedLLMProviderAdapter;
import com.edasm.reasoning.config.EdasmTopicsProperties;
import com.edasm.reasoning.model.ActionIntent;
import com.edasm.reasoning.model.LLMRequest;
import com.edasm.reasoning.model.LLMResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReasoningOrchestratorServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private EdasmTopicsProperties topicsProperties;
    private SimulatedLLMProviderAdapter simulatedAdapter;
    private ReasoningOrchestratorService orchestratorService;

    @Captor
    private ArgumentCaptor<String> topicCaptor;

    @Captor
    private ArgumentCaptor<String> keyCaptor;

    @Captor
    private ArgumentCaptor<Object> valueCaptor;

    @BeforeEach
    void setUp() {
        topicsProperties = new EdasmTopicsProperties();
        topicsProperties.setActionCommandsTopic("edasm.actions.commands");
        topicsProperties.setReasoningResponsesTopic("edasm.reasoning.responses");
        topicsProperties.setContextEventsTopic("edasm.context.events");
        topicsProperties.setDlqTopic("edasm.dlq");

        simulatedAdapter = new SimulatedLLMProviderAdapter("test-simulated", 100, true);
        orchestratorService = new ReasoningOrchestratorService(
                List.of(simulatedAdapter), kafkaTemplate, topicsProperties);
    }

    private CanonicalEventEnvelope createContextEvent(String sessionId, String eventId,
                                                       String correlationId, String text) {
        return CanonicalEventEnvelope.builder()
                .eventId(eventId)
                .eventType("context.built")
                .sessionId(sessionId)
                .tenantId("tenant-a")
                .correlationId(correlationId)
                .causationId(eventId)
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .payload(Map.of("text", text))
                .build();
    }

    @Test
    void testReasonWithSimulatedProvider() {
        String sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);
        String eventId = UUID.randomUUID().toString();
        String correlationId = UUID.randomUUID().toString();

        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        CanonicalEventEnvelope contextEvent = createContextEvent(sessionId, eventId, correlationId, "Hello, EDASM!");

        LLMResponse response = orchestratorService.reason(contextEvent);

        assertNotNull(response);
        assertTrue(response.isSuccess(), "Reasoning should succeed with simulated provider");
        assertEquals("test-simulated", response.getModelProvider());
        assertNotNull(response.getRawContent());
        assertTrue(response.getTotalTokens() > 0);
        assertNotNull(response.getActionIntents());
        assertFalse(response.getActionIntents().isEmpty());

        ActionIntent intent = response.getActionIntents().get(0);
        assertEquals(sessionId, intent.getSessionId());
        assertEquals("reply_to_user", intent.getActionType());
        assertTrue(intent.getConfidence() > 0);
    }

    @Test
    void testReasonEmitsActionCommand() {
        String sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);

        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        CanonicalEventEnvelope contextEvent = createContextEvent(
                sessionId, UUID.randomUUID().toString(), UUID.randomUUID().toString(), "test");

        orchestratorService.reason(contextEvent);

        verify(kafkaTemplate, atLeast(1)).send(topicCaptor.capture(), keyCaptor.capture(), valueCaptor.capture());

        List<String> topics = topicCaptor.getAllValues();
        assertTrue(topics.contains("edasm.actions.commands"), "Should emit to action commands topic");
    }

    @Test
    void testReasonEmitsCompletedEvent() {
        String sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);

        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        CanonicalEventEnvelope contextEvent = createContextEvent(
                sessionId, UUID.randomUUID().toString(), UUID.randomUUID().toString(), "test");

        orchestratorService.reason(contextEvent);

        verify(kafkaTemplate, atLeast(2)).send(topicCaptor.capture(), keyCaptor.capture(), valueCaptor.capture());

        List<String> topics = topicCaptor.getAllValues();
        assertTrue(topics.contains("edasm.reasoning.responses"), "Should emit to reasoning responses topic");
    }

    @Test
    void testReasonReturnsResponseOnProviderFailure() {
        LLMProviderAdapter failingProvider = mock(LLMProviderAdapter.class);
        when(failingProvider.isAvailable()).thenReturn(true);
        when(failingProvider.getPriority()).thenReturn(50);
        when(failingProvider.getProviderName()).thenReturn("failing");
        when(failingProvider.invoke(any())).thenThrow(new RuntimeException("Provider unavailable"));

        LLMProviderAdapter fallbackProvider = mock(LLMProviderAdapter.class);
        when(fallbackProvider.isAvailable()).thenReturn(true);
        when(fallbackProvider.getPriority()).thenReturn(100);
        when(fallbackProvider.getProviderName()).thenReturn("fallback");
        LLMResponse fallbackResponse = new LLMResponse("sid", "cid", true);
        fallbackResponse.setModelProvider("fallback");
        when(fallbackProvider.invoke(any())).thenReturn(fallbackResponse);

        ReasoningOrchestratorService serviceWithFallback = new ReasoningOrchestratorService(
                List.of(failingProvider, fallbackProvider), kafkaTemplate, topicsProperties);

        LLMRequest request = new LLMRequest("sid", "cid", "tenant", "prompt", "user", null);
        LLMResponse response = serviceWithFallback.invokeBestAvailableProvider(request);

        assertTrue(response.isSuccess());
        assertEquals("fallback", response.getModelProvider());
    }

    @Test
    void testReasonFailsWhenNoProviderAvailable() {
        LLMProviderAdapter unavailableProvider = mock(LLMProviderAdapter.class);
        when(unavailableProvider.isAvailable()).thenReturn(false);

        ReasoningOrchestratorService serviceWithNoProviders = new ReasoningOrchestratorService(
                List.of(unavailableProvider), kafkaTemplate, topicsProperties);

        LLMRequest request = new LLMRequest("sid", "cid", "tenant", "prompt", "user", null);
        LLMResponse response = serviceWithNoProviders.invokeBestAvailableProvider(request);

        assertFalse(response.isSuccess());
        assertTrue(response.getErrorMessage().contains("No LLM providers"));
    }

    @Test
    void testEventTypeMappingToCompletedState() {
        String sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);

        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        CanonicalEventEnvelope contextEvent = createContextEvent(
                sessionId, UUID.randomUUID().toString(), UUID.randomUUID().toString(), "test");

        orchestratorService.reason(contextEvent);

        verify(kafkaTemplate, atLeast(1)).send(eq("edasm.reasoning.responses"), anyString(), valueCaptor.capture());

        Object sentValue = valueCaptor.getAllValues().stream()
                .filter(v -> v instanceof CanonicalEventEnvelope)
                .findFirst()
                .orElse(null);

        assertNotNull(sentValue);
        CanonicalEventEnvelope sentEvent = (CanonicalEventEnvelope) sentValue;
        assertEquals("reasoning.completed", sentEvent.getEventType());
        assertEquals(sessionId, sentEvent.getSessionId());
    }
}