package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Adapter for generic webhook payloads.
 * Handles standard webhook formats with event type, session, and tenant metadata.
 * Per FR-028: canonical ingress interface for external event producers.
 */
@Component
public class WebhookEventAdapter implements EventAdapter {

    private static final Logger log = LoggerFactory.getLogger(WebhookEventAdapter.class);

    private final Clock clock;

    public WebhookEventAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String getAdapterId() {
        return "webhook";
    }

    @Override
    public CanonicalEventEnvelope transform(Object source, String tenantId, Map<String, Object> metadata) {
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = source instanceof Map ? (Map<String, Object>) source : Map.of();

        String eventType = (String) payload.getOrDefault("eventType", "webhook.event.received");
        String sessionId = (String) payload.getOrDefault("sessionId", UUID.randomUUID().toString());
        Object eventPayload = payload.getOrDefault("payload", payload);

        CanonicalEventEnvelope envelope = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .sessionId(sessionId)
                .tenantId(tenantId)
                .correlationId(UUID.randomUUID().toString())
                .causationId((String) metadata.getOrDefault("causationId", null))
                .occurredAt(clock.instant())
                .schemaVersion("1.0")
                .payload(eventPayload)
                .metadata(metadata)
                .build();

        log.info("WebhookAdapter transformed event sessionId={} type={}", sessionId, eventType);
        return envelope;
    }

    @Override
    public boolean supports(Object source) {
        return source instanceof Map;
    }
}