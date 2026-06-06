package com.edasm.memory.model;

import java.time.Instant;
import java.util.Map;

public class MemorySearchRequest {

    private String sessionId;
    private String query;
    private int topK = 10;
    private Map<String, String> metadataFilters;
    private Instant startTime;
    private Instant endTime;

    public MemorySearchRequest() {
    }

    public MemorySearchRequest(String sessionId, String query, int topK,
                               Map<String, String> metadataFilters,
                               Instant startTime, Instant endTime) {
        this.sessionId = sessionId;
        this.query = query;
        this.topK = topK;
        this.metadataFilters = metadataFilters;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // --- Getters and Setters ---

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public Map<String, String> getMetadataFilters() {
        return metadataFilters;
    }

    public void setMetadataFilters(Map<String, String> metadataFilters) {
        this.metadataFilters = metadataFilters;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public void setStartTime(Instant startTime) {
        this.startTime = startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }
}
