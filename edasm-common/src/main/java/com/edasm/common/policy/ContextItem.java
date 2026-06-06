package com.edasm.common.policy;

import java.util.Map;

public class ContextItem {

    private final String id;
    private final String content;
    private final double relevanceScore;
    private final long tokenCount;
    private final Map<String, Object> metadata;

    public ContextItem(String id, String content, double relevanceScore,
                       long tokenCount, Map<String, Object> metadata) {
        this.id = id;
        this.content = content;
        this.relevanceScore = relevanceScore;
        this.tokenCount = tokenCount;
        this.metadata = metadata;
    }

    public String getId() { return id; }
    public String getContent() { return content; }
    public double getRelevanceScore() { return relevanceScore; }
    public long getTokenCount() { return tokenCount; }
    public Map<String, Object> getMetadata() { return metadata; }
}