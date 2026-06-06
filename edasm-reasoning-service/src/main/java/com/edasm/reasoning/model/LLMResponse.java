package com.edasm.reasoning.model;

import java.time.Instant;
import java.util.List;

public class LLMResponse {

    private String sessionId;
    private String correlationId;
    private boolean success;
    private String rawContent;
    private List<ActionIntent> actionIntents;
    private String modelProvider;
    private long promptTokens;
    private long completionTokens;
    private long totalTokens;
    private Instant timestamp;
    private String errorMessage;

    public LLMResponse() {
        this.timestamp = Instant.now();
    }

    public LLMResponse(String sessionId, String correlationId, boolean success) {
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.success = success;
        this.timestamp = Instant.now();
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getRawContent() { return rawContent; }
    public void setRawContent(String rawContent) { this.rawContent = rawContent; }

    public List<ActionIntent> getActionIntents() { return actionIntents; }
    public void setActionIntents(List<ActionIntent> actionIntents) { this.actionIntents = actionIntents; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    public long getPromptTokens() { return promptTokens; }
    public void setPromptTokens(long promptTokens) { this.promptTokens = promptTokens; }

    public long getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(long completionTokens) { this.completionTokens = completionTokens; }

    public long getTotalTokens() { return totalTokens; }
    public void setTotalTokens(long totalTokens) { this.totalTokens = totalTokens; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}