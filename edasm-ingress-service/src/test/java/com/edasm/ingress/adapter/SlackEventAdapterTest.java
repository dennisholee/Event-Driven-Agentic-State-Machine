package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SlackEventAdapterTest {

    private SlackEventAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new SlackEventAdapter(
                Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneId.of("UTC")));
    }

    @Test
    void shouldTransformSlackMessageEvent() {
        Map<String, Object> slackPayload = Map.of(
                "event", Map.of(
                        "type", "message",
                        "channel", "C12345",
                        "user", "U67890",
                        "text", "Hello world",
                        "ts", "1234567890.123456"
                ),
                "team_id", "T001",
                "api_app_id", "A001"
        );

        CanonicalEventEnvelope envelope = adapter.transform(slackPayload, "tenant-a", Map.of());

        assertEquals("slack.message", envelope.getEventType());
        assertTrue(envelope.getSessionId().startsWith("slack:C12345:"));
        assertEquals("tenant-a", envelope.getTenantId());
        assertNotNull(envelope.getPayload());
        assertNotNull(envelope.getMetadata());
    }

    @Test
    void shouldSupportSlackPayload() {
        assertTrue(adapter.supports(Map.of("event", Map.of("type", "message", "channel", "C1"))));
        assertFalse(adapter.supports("string"));
        assertFalse(adapter.supports(Map.of("key", "value")));
    }

    @Test
    void shouldHandleMinimalPayload() {
        CanonicalEventEnvelope envelope = adapter.transform(Map.of("type", "hello", "channel", "C1"), "tenant-b", Map.of());
        assertEquals("slack.hello", envelope.getEventType());
        assertNotNull(envelope.getEventId());
    }

    @Test
    void shouldIncludeSlackMetadata() {
        Map<String, Object> slackPayload = Map.of(
                "event", Map.of("type", "reaction_added", "channel", "C1", "user", "U1"),
                "team_id", "T002"
        );

        CanonicalEventEnvelope envelope = adapter.transform(slackPayload, "tenant-c", Map.of());
        assertNotNull(envelope.getMetadata());
    }
}