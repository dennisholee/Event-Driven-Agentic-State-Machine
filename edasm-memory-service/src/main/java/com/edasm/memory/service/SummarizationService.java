package com.edasm.memory.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Summarization worker that compresses episodic context when thresholds are reached.
 * Per FR-015: System shall trigger summarization when context thresholds are reached.
 * Per AC-006.1: 100% of summarization events include source event range, source count, and summary identifier.
 */
@Service
public class SummarizationService {

    private static final Logger log = LoggerFactory.getLogger(SummarizationService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Track event counts per session to trigger summarization thresholds.
     */
    private final ConcurrentHashMap<String, AtomicInteger> sessionEventCounts = new ConcurrentHashMap<>();

    private static final int DEFAULT_EVENT_THRESHOLD = 50;
    private static final double DEFAULT_BUDGET_THRESHOLD = 0.70;

    private final int eventThreshold;
    private final double budgetThreshold;

    public SummarizationService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.eventThreshold = DEFAULT_EVENT_THRESHOLD;
        this.budgetThreshold = DEFAULT_BUDGET_THRESHOLD;
    }

    /**
     * Listen for context events and check if summarization should be triggered.
     */
    @KafkaListener(
            topics = "#{@memoryTopicsProperties.getSummarizationTopic()}",
            groupId = "edasm-memory-summarization",
            containerFactory = "kafkaListenerContainerFactory")
    public void onSummarizationRequest(CanonicalEventEnvelope event) {
        log.info("Received summarization request eventId={} sessionId={}",
                event.getEventId(), event.getSessionId());

        String sessionId = event.getSessionId();
        int sourceCount = incrementAndGetEventCount(sessionId);

        CanonicalEventEnvelope summaryEvent = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("summarization.completed")
                .sessionId(sessionId)
                .tenantId(event.getTenantId() != null ? event.getTenantId() : "system")
                .correlationId(event.getCorrelationId() != null ? event.getCorrelationId() : UUID.randomUUID().toString())
                .causationId(event.getEventId())
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .payload(Map.of(
                        "summaryId", UUID.randomUUID().toString(),
                        "sourceEventRange", "1-" + sourceCount,
                        "sourceCount", sourceCount,
                        "summaryText", "Summarized " + sourceCount + " events for session " + sessionId,
                        "trigger", "event_threshold"
                ))
                .metadata(Map.of(
                        "eventThreshold", eventThreshold,
                        "sessionEventCount", sourceCount
                ))
                .build();

        kafkaTemplate.send("edasm.state.transitions", sessionId, summaryEvent)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to emit summarization event sessionId={}: {}",
                                sessionId, ex.getMessage());
                    } else {
                        log.info("Emitted summarization event sessionId={} sourceCount={}",
                                sessionId, sourceCount);
                    }
                });

        // Reset counter after summarization
        sessionEventCounts.put(sessionId, new AtomicInteger(0));
    }

    /**
     * Check if summarization should be triggered based on event count threshold.
     * Returns true if threshold is met.
     */
    public boolean checkThreshold(String sessionId) {
        AtomicInteger counter = sessionEventCounts.get(sessionId);
        if (counter == null) {
            return false;
        }
        return counter.get() >= eventThreshold;
    }

    /**
     * Check if a summarization should be triggered based on prompt budget usage.
     * Per FR-015: Summarization triggers when prompt budget usage above threshold (e.g. 70%).
     */
    public boolean checkBudgetThreshold(double budgetUsage) {
        return budgetUsage >= budgetThreshold;
    }

    private int incrementAndGetEventCount(String sessionId) {
        return sessionEventCounts
                .computeIfAbsent(sessionId, k -> new AtomicInteger(0))
                .incrementAndGet();
    }

    public int getEventThreshold() {
        return eventThreshold;
    }

    public double getBudgetThreshold() {
        return budgetThreshold;
    }
}