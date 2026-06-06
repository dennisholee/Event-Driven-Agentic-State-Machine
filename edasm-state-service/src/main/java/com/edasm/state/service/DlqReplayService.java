package com.edasm.state.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dead-letter queue consumer with replay support.
 * Per FR-023: System shall support dead-letter handling and replay operations.
 * Captures failed events for inspection and provides replay capability.
 */
@Service
public class DlqReplayService {

    private static final Logger log = LoggerFactory.getLogger(DlqReplayService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ConcurrentHashMap<String, DlqEntry> deadLetterStore = new ConcurrentHashMap<>();

    private static final String DLQ_TOPIC = "edasm.dlq";

    public DlqReplayService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = DLQ_TOPIC, groupId = "edasm-dlq-replay")
    public void consumeDlqEvent(CanonicalEventEnvelope envelope) {
        log.warn("Received DLQ event eventId={} sessionId={} type={}",
                envelope.getEventId(), envelope.getSessionId(), envelope.getEventType());

        DlqEntry entry = new DlqEntry(
                envelope.getEventId(),
                envelope,
                Instant.now(),
                "Captured from DLQ topic"
        );
        deadLetterStore.put(envelope.getEventId(), entry);
    }

    /**
     * Replay a single dead-letter event back to its original topic.
     */
    public boolean replayEvent(String eventId) {
        DlqEntry entry = deadLetterStore.get(eventId);
        if (entry == null) {
            log.warn("No DLQ entry found for eventId={}", eventId);
            return false;
        }

        CanonicalEventEnvelope envelope = entry.envelope;
        String originalTopic = determineOriginalTopic(envelope);

        try {
            kafkaTemplate.send(originalTopic, envelope.getSessionId(), envelope)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Replay failed for eventId={}: {}", eventId, ex.getMessage());
                        } else {
                            log.info("Replayed event eventId={} to topic={}", eventId, originalTopic);
                        }
                    });
            return true;
        } catch (Exception e) {
            log.error("Failed to replay event eventId={}: {}", eventId, e.getMessage());
            return false;
        }
    }

    /**
     * Replay all dead-letter events for a given session.
     */
    public int replaySessionEvents(String sessionId) {
        int count = 0;
        for (DlqEntry entry : deadLetterStore.values()) {
            if (sessionId.equals(entry.envelope.getSessionId())) {
                if (replayEvent(entry.eventId)) {
                    count++;
                }
            }
        }
        log.info("Replayed {} events for sessionId={}", count, sessionId);
        return count;
    }

    /**
     * Replay all dead-letter events.
     */
    public int replayAllEvents() {
        int count = 0;
        for (DlqEntry entry : deadLetterStore.values()) {
            if (replayEvent(entry.eventId)) {
                count++;
            }
        }
        log.info("Replayed all {} DLQ events", count);
        return count;
    }

    /**
     * List all dead-letter entries.
     */
    public List<DlqEntry> listDeadLetters() {
        return new ArrayList<>(deadLetterStore.values());
    }

    /**
     * Get count of dead-letter entries.
     */
    public int getDeadLetterCount() {
        return deadLetterStore.size();
    }

    private String determineOriginalTopic(CanonicalEventEnvelope envelope) {
        String eventType = envelope.getEventType();
        return switch (eventType) {
            case "user.message.received", "event.routed" -> "edasm.ingress.events";
            case "context.built" -> "edasm.context.events";
            case "reasoning.completed", "reasoning.failed" -> "edasm.reasoning.responses";
            case "action.pending", "action.completed", "action.failed" ->
                    "edasm.actions.observations";
            case "state.transition" -> "edasm.state.transitions";
            default -> "edasm.ingress.events";
        };
    }

    /**
     * Immutable entry for dead-letter storage.
     */
    public static class DlqEntry {
        private final String eventId;
        private final CanonicalEventEnvelope envelope;
        private final Instant capturedAt;
        private final String reason;

        public DlqEntry(String eventId, CanonicalEventEnvelope envelope,
                        Instant capturedAt, String reason) {
            this.eventId = eventId;
            this.envelope = envelope;
            this.capturedAt = capturedAt;
            this.reason = reason;
        }

        public String getEventId() { return eventId; }
        public CanonicalEventEnvelope getEnvelope() { return envelope; }
        public Instant getCapturedAt() { return capturedAt; }
        public String getReason() { return reason; }
    }
}