package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AdapterRegistryTest {

    private AdapterRegistry registry;
    private EventAdapter slackAdapter;
    private EventAdapter webhookAdapter;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneId.of("UTC"));
        slackAdapter = new SlackEventAdapter(clock);
        webhookAdapter = new WebhookEventAdapter(clock);
        registry = new AdapterRegistry(List.of(slackAdapter, webhookAdapter));
    }

    @Test
    void shouldReturnAdapterById() {
        assertEquals(slackAdapter, registry.getById("slack"));
        assertEquals(webhookAdapter, registry.getById("webhook"));
    }

    @Test
    void shouldReturnNullForUnknownId() {
        assertNull(registry.getById("unknown"));
    }

    @Test
    void shouldAutoDetectAdapterBySourceType() {
        Map<String, Object> slackPayload = Map.of("event", Map.of("type", "message", "channel", "C1"));
        assertEquals(slackAdapter, registry.findAdapter(slackPayload));

        Map<String, Object> webhookPayload = Map.of("eventType", "order.created");
        assertEquals(webhookAdapter, registry.findAdapter(webhookPayload));
    }

    @Test
    void shouldReturnNullForUnsupportedSource() {
        assertNull(registry.findAdapter("string"));
        assertNull(registry.findAdapter(123));
    }

    @Test
    void shouldListAllAdapterIds() {
        List<String> ids = registry.getAvailableAdapterIds();
        assertTrue(ids.contains("slack"));
        assertTrue(ids.contains("webhook"));
        assertEquals(2, ids.size());
    }
}