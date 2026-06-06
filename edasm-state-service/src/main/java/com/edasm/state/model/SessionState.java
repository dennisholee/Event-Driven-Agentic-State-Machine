package com.edasm.state.model;

import java.time.Instant;

public class SessionState {
    private String sessionId;
    private String currentState;
    private long stateVersion;
    private String previousState;
    private Instant createdAt;
    private Instant updatedAt;
    private String lastEventId;

    public SessionState() {}

    public SessionState(String sessionId, String currentState, long stateVersion) {
        this.sessionId = sessionId;
        this.currentState = currentState;
        this.stateVersion = stateVersion;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getCurrentState() { return currentState; }
    public void setCurrentState(String currentState) { this.currentState = currentState; }
    public long getStateVersion() { return stateVersion; }
    public void setStateVersion(long stateVersion) { this.stateVersion = stateVersion; }
    public String getPreviousState() { return previousState; }
    public void setPreviousState(String previousState) { this.previousState = previousState; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getLastEventId() { return lastEventId; }
    public void setLastEventId(String lastEventId) { this.lastEventId = lastEventId; }
}