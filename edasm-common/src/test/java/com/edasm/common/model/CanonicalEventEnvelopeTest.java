package com.edasm.common.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CanonicalEventEnvelopeTest {

    @Test
    void shouldBuildCompleteEnvelope() {
        Instant now = Instant.now();
        CanonicalEventEnvelope envelope = CanonicalEventEnvelope.builder()
                .eventId("evt-1")
                .eventType("order.created")
                .sessionId("session-1")
                .tenantId("tenant-a")
                .correlationId("corr-1")
                .causationId("cause-1")
                .occurredAt(now)
                .schemaVersion("1.0")
                .payload(Map.of("orderId", "ORD-001"))
                .metadata(Map.of("source", "webhook"))
                .build();

        assertEquals("evt-1", envelope.getEventId());
        assertEquals("order.created", envelope.getEventType());
        assertEquals("session-1", envelope.getSessionId());
        assertEquals("tenant-a", envelope.getTenantId());
        assertEquals("corr-1", envelope.getCorrelationId());
        assertEquals("cause-1", envelope.getCausationId());
        assertEquals(now, envelope.getOccurredAt());
        assertEquals("1.0", envelope.getSchemaVersion());
        assertNotNull(envelope.getPayload());
        assertNotNull(envelope.getMetadata());
    }

    @Test
    void shouldAcceptNullOptionalFields() {
        CanonicalEventEnvelope envelope = CanonicalEventEnvelope.builder()
                .eventId("evt-2")
                .eventType("test.event")
                .sessionId("session-2")
                .tenantId("tenant-b")
                .occurredAt(Instant.now())
                .build();

        assertNull(envelope.getCorrelationId());
        assertNull(envelope.getCausationId());
        assertNull(envelope.getSchemaVersion());
        assertNull(envelope.getPayload());
        assertNull(envelope.getMetadata());
    }

    @Test
    void shouldRejectMissingEventId() {
        assertThrows(IllegalStateException.class, () ->
                CanonicalEventEnvelope.builder()
                        .eventType("test")
                        .sessionId("s1")
                        .tenantId("t1")
                        .occurredAt(Instant.now())
                        .build());
    }

    @Test
    void shouldRejectMissingEventType() {
        assertThrows(IllegalStateException.class, () ->
                CanonicalEventEnvelope.builder()
                        .eventId("evt-3")
                        .sessionId("s1")
                        .tenantId("t1")
                        .occurredAt(Instant.now())
                        .build());
    }

    @Test
    void shouldRejectMissingSessionId() {
        assertThrows(IllegalStateException.class, () ->
                CanonicalEventEnvelope.builder()
                        .eventId("evt-4")
                        .eventType("test")
                        .tenantId("t1")
                        .occurredAt(Instant.now())
                        .build());
    }

    @Test
    void shouldRejectMissingTenantId() {
        assertThrows(IllegalStateException.class, () ->
                CanonicalEventEnvelope.builder()
                        .eventId("evt-5")
                        .eventType("test")
                        .sessionId("s1")
                        .occurredAt(Instant.now())
                        .build());
    }

    @Test
    void shouldRejectMissingOccurredAt() {
        assertThrows(IllegalStateException.class, () ->
                CanonicalEventEnvelope.builder()
                        .eventId("evt-6")
                        .eventType("test")
                        .sessionId("s1")
                        .tenantId("t1")
                        .build());
    }
}