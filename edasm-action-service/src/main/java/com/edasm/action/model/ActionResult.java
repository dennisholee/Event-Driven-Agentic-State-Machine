package com.edasm.action.model;

import java.time.Instant;

/**
 * Represents the outcome of an action execution.
 * Per FR-019: retries, timeout policies, and compensation paths.
 * Per FR-020: side-effecting activities are auditable.
 */
public class ActionResult {

    private String actionId;
    private String actionType;
    private String sessionId;
    private String correlationId;
    private String status; // PENDING, COMPLETED, FAILED, COMPENSATED
    private String message;
    private Instant startedAt;
    private Instant completedAt;
    private int retryCount;
    private boolean compensated;

    public ActionResult() {}

    public ActionResult(String actionId, String actionType, String sessionId,
                        String correlationId, String status, String message) {
        this.actionId = actionId;
        this.actionType = actionType;
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.status = status;
        this.message = message;
        this.startedAt = Instant.now();
    }

    public String getActionId() { return actionId; }
    public void setActionId(String actionId) { this.actionId = actionId; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }

    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }

    public boolean isCompensated() { return compensated; }
    public void setCompensated(boolean compensated) { this.compensated = compensated; }
}