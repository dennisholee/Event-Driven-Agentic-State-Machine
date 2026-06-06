package com.edasm.ingress.model;

public class IngestResponse {

    private final String eventId;
    private final String sessionId;
    private final String topic;
    private final String status;

    public IngestResponse(String eventId, String sessionId, String topic, String status) {
        this.eventId = eventId;
        this.sessionId = sessionId;
        this.topic = topic;
        this.status = status;
    }

    public String getEventId() {
        return eventId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTopic() {
        return topic;
    }

    public String getStatus() {
        return status;
    }
}
