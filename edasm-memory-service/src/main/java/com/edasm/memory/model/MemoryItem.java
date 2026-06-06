package com.edasm.memory.model;

import java.time.Instant;
import java.util.Map;

public class MemoryItem {

    private String id;
    private String sessionId;
    private String eventType;
    private String content;
    private Instant timestamp;
    private Map<String, Object> metadata;

    // Episodic memory fields
    private long sequenceNumber;

    // Semantic memory fields
    private float[] embedding;
    private double score;

    public MemoryItem() {
    }

    public MemoryItem(String id, String sessionId, String eventType, String content,
                      Instant timestamp, Map<String, Object> metadata) {
        this.id = id;
        this.sessionId = sessionId;
        this.eventType = eventType;
        this.content = content;
        this.timestamp = timestamp;
        this.metadata = metadata;
        this.sequenceNumber = 0;
        this.embedding = null;
        this.score = 0.0;
    }

    // --- Getters and Setters ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(long sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(float[] embedding) {
        this.embedding = embedding;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}
