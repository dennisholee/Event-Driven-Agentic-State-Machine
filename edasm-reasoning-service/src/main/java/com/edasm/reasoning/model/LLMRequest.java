package com.edasm.reasoning.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Map;

public class LLMRequest {

    @NotBlank
    private String sessionId;

    @NotBlank
    private String correlationId;

    @NotBlank
    private String tenantId;

    @NotBlank
    private String systemPrompt;

    @NotBlank
    private String userPrompt;

    private String assembledContext;

    private Map<String, Object> metadata;

    private Instant timestamp;

    public LLMRequest() {
        this.timestamp = Instant.now();
    }

    public LLMRequest(String sessionId, String correlationId, String tenantId,
                      String systemPrompt, String userPrompt, String assembledContext) {
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.tenantId = tenantId;
        this.systemPrompt = systemPrompt;
        this.userPrompt = userPrompt;
        this.assembledContext = assembledContext;
        this.timestamp = Instant.now();
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getUserPrompt() { return userPrompt; }
    public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }

    public String getAssembledContext() { return assembledContext; }
    public void setAssembledContext(String assembledContext) { this.assembledContext = assembledContext; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}