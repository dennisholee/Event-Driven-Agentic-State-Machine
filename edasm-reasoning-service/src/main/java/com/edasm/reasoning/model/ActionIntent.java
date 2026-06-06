package com.edasm.reasoning.model;

import java.time.Instant;
import java.util.Map;

public class ActionIntent {

    private String actionId;
    private String actionType;
    private String sessionId;
    private String correlationId;
    private String tenantId;
    private Map<String, Object> parameters;
    private double confidence;
    private String reasoning;
    private Instant timestamp;

    public ActionIntent() {
        this.timestamp = Instant.now();
    }

    public ActionIntent(String actionId, String actionType, String sessionId,
                        String correlationId, String tenantId,
                        Map<String, Object> parameters, double confidence, String reasoning) {
        this.actionId = actionId;
        this.actionType = actionType;
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.tenantId = tenantId;
        this.parameters = parameters;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.timestamp = Instant.now();
    }

    public String getActionId() { return actionId; }
    public void setActionId(String actionId) { this.actionId = actionId; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public Map<String, Object> getParameters() { return parameters; }
    public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }

    public String getReasoning() { return reasoning; }
    public void setReasoning(String reasoning) { this.reasoning = reasoning; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}