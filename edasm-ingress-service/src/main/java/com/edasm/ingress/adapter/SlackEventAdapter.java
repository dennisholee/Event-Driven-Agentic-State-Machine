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
 * Adapter for Slack event API payloads.
 * Transforms Slack Events API format to canonical event envelopes.
 * Per FR-028: canonical ingress interface for external agent frameworks.
 */
@Component
public class SlackEventAdapter implements EventAdapter {

    private static final Logger log = LoggerFactory.getLogger(SlackEventAdapter.class);

    private final Clock clock;

    public SlackEventAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String getAdapterId() {
        return "slack";
    }

    @Override
    public CanonicalEventEnvelope transform(Object source, String tenantId, Map<String, Object> metadata) {
        @SuppressWarnings("unchecked")
        Map<String, Object> slackPayload = source instanceof Map ? (Map<String, Object>) source : Map.of();

        @SuppressWarnings("unchecked")
        Map<String, Object> event = (Map<String, Object>) slackPayload.getOrDefault("event", slackPayload);

        String eventType = "slack." + event.getOrDefault("type", "unknown");
        String channel = (String) event.getOrDefault("channel", "unknown");
        String user = (String) event.getOrDefault("user", "unknown");
        String text = (String) event.getOrDefault("text", "");
        String sessionId = "slack:" + channel + ":" + event.getOrDefault("ts", UUID.randomUUID().toString());

        CanonicalEventEnvelope envelope = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .sessionId(sessionId)
                .tenantId(tenantId)
                .correlationId(UUID.randomUUID().toString())
                .causationId((String) metadata.getOrDefault("causationId", null))
                .occurredAt(clock.instant())
                .schemaVersion("1.0")
                .payload(Map.of("text", text, "user", user, "channel", channel))
                .metadata(Map.of("adapter", "slack", "teamId",
                        slackPayload.getOrDefault("team_id", "unknown"), "apiAppId",
                        slackPayload.getOrDefault("api_app_id", "")))
                .build();

        log.info("SlackAdapter transformed event sessionId={} type={} channel={}", sessionId, eventType, channel);
        return envelope;
    }

    @Override
    public boolean supports(Object source) {
        if (!(source instanceof Map)) return false;
        Map<?, ?> payload = (Map<?, ?>) source;
        return payload.containsKey("event") || (payload.containsKey("type") && payload.containsKey("channel"));
    }
}