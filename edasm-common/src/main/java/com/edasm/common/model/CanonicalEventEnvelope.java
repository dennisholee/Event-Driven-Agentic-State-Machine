package com.edasm.common.model;

import java.time.Instant;
import java.util.Map;

public class CanonicalEventEnvelope {

    private String eventId;
    private String eventType;
    private String sessionId;
    private String tenantId;
    private String correlationId;
    private String causationId;
    private Instant occurredAt;
    private String schemaVersion;
    private Object payload;
    private Map<String, Object> metadata;

    // No-arg constructor for Jackson deserialization
    public CanonicalEventEnvelope() {
        this.occurredAt = Instant.now();
    }

    private CanonicalEventEnvelope(Builder builder) {
        this.eventId = builder.eventId;
        this.eventType = builder.eventType;
        this.sessionId = builder.sessionId;
        this.tenantId = builder.tenantId;
        this.correlationId = builder.correlationId;
        this.causationId = builder.causationId;
        this.occurredAt = builder.occurredAt;
        this.schemaVersion = builder.schemaVersion;
        this.payload = builder.payload;
        this.metadata = builder.metadata;
    }

    public static Builder builder() { return new Builder(); }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public String getCausationId() { return causationId; }
    public void setCausationId(String causationId) { this.causationId = causationId; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public String getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(String schemaVersion) { this.schemaVersion = schemaVersion; }
    public Object getPayload() { return payload; }
    public void setPayload(Object payload) { this.payload = payload; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public static class Builder {
        private String eventId;
        private String eventType;
        private String sessionId;
        private String tenantId;
        private String correlationId;
        private String causationId;
        private Instant occurredAt;
        private String schemaVersion;
        private Object payload;
        private Map<String, Object> metadata;

        public Builder eventId(String eventId) { this.eventId = eventId; return this; }
        public Builder eventType(String eventType) { this.eventType = eventType; return this; }
        public Builder sessionId(String sessionId) { this.sessionId = sessionId; return this; }
        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder correlationId(String correlationId) { this.correlationId = correlationId; return this; }
        public Builder causationId(String causationId) { this.causationId = causationId; return this; }
        public Builder occurredAt(Instant occurredAt) { this.occurredAt = occurredAt; return this; }
        public Builder schemaVersion(String schemaVersion) { this.schemaVersion = schemaVersion; return this; }
        public Builder payload(Object payload) { this.payload = payload; return this; }
        public Builder metadata(Map<String, Object> metadata) { this.metadata = metadata; return this; }

        public CanonicalEventEnvelope build() {
            if (eventId == null) throw new IllegalStateException("eventId is required");
            if (eventType == null) throw new IllegalStateException("eventType is required");
            if (sessionId == null) throw new IllegalStateException("sessionId is required");
            if (tenantId == null) throw new IllegalStateException("tenantId is required");
            if (occurredAt == null) throw new IllegalStateException("occurredAt is required");
            return new CanonicalEventEnvelope(this);
        }
    }
}