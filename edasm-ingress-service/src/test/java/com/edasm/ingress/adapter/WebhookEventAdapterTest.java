package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WebhookEventAdapterTest {

    private WebhookEventAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new WebhookEventAdapter(
                Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneId.of("UTC")));
    }

    @Test
    void shouldTransformWebhookPayload() {
        Map<String, Object> payload = Map.of(
                "eventType", "order.created",
                "sessionId", "session-123",
                "payload", Map.of("orderId", "ORD-001")
        );

        CanonicalEventEnvelope envelope = adapter.transform(payload, "tenant-a", Map.of("source", "shopify"));

        assertEquals("order.created", envelope.getEventType());
        assertEquals("session-123", envelope.getSessionId());
        assertEquals("tenant-a", envelope.getTenantId());
        assertNotNull(envelope.getEventId());
        assertNotNull(envelope.getCorrelationId());
    }

    @Test
    void shouldSupportMapPayloads() {
        assertTrue(adapter.supports(Map.of("key", "value")));
        assertFalse(adapter.supports("string"));
        assertFalse(adapter.supports(123));
    }

    @Test
    void shouldGenerateDefaultValuesForMissingFields() {
        CanonicalEventEnvelope envelope = adapter.transform(Map.of("text", "hello"), "tenant-b", Map.of());
        assertNotNull(envelope.getEventId());
        assertNotNull(envelope.getSessionId());
        assertTrue(envelope.getEventType().startsWith("webhook"));
    }
}