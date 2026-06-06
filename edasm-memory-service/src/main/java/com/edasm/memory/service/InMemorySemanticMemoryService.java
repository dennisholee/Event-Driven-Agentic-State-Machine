package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * In-memory semantic memory service (default backend).
 * Per FR-011: maintain semantic memory for long-term retrieval via vector similarity.
 */
public class InMemorySemanticMemoryService extends SemanticMemoryService {

    private static final Logger log = LoggerFactory.getLogger(InMemorySemanticMemoryService.class);

    private final List<MemoryItem> index = new CopyOnWriteArrayList<>();

    @Override
    public MemoryItem index(String sessionId, String content, Map<String, Object> metadata) {
        String id = UUID.randomUUID().toString();
        float[] embedding = computeMockEmbedding(content);

        MemoryItem item = new MemoryItem(id, sessionId, null, content, Instant.now(), metadata);
        item.setEmbedding(embedding);
        index.add(item);

        log.info("Indexed semantic memory item sessionId={} id={} dim={}", sessionId, id, embedding.length);
        return item;
    }

    @Override
    public MemorySearchResult search(String query, String sessionId, int topK, Map<String, String> metadataFilters) {
        long startTime = System.currentTimeMillis();
        float[] queryEmbedding = computeMockEmbedding(query);

        List<MemoryItem> candidates = index.stream()
                .filter(item -> sessionId == null || sessionId.equals(item.getSessionId()))
                .filter(item -> matchesMetadataFilters(item, metadataFilters))
                .collect(Collectors.toList());

        List<MemoryItem> scored = candidates.stream()
                .peek(item -> item.setScore(cosineSimilarity(queryEmbedding, item.getEmbedding())))
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(topK)
                .collect(Collectors.toList());

        long elapsed = System.currentTimeMillis() - startTime;
        log.info("Semantic search returned {}/{} results in {}ms", scored.size(), candidates.size(), elapsed);

        return new MemorySearchResult(scored, scored.size(), elapsed);
    }

    @Override
    public List<MemoryItem> searchByMetadata(String sessionId, Map<String, String> filters) {
        return index.stream()
                .filter(item -> sessionId == null || sessionId.equals(item.getSessionId()))
                .filter(item -> matchesMetadataFilters(item, filters))
                .collect(Collectors.toList());
    }

    private float[] computeMockEmbedding(String text) {
        float[] embedding = new float[64];
        int hash = text.hashCode();
        Random random = new Random(hash);
        for (int i = 0; i < embedding.length; i++) {
            embedding[i] = random.nextFloat() * 2.0f - 1.0f;
        }
        float norm = 0;
        for (float v : embedding) norm += v * v;
        norm = (float) Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < embedding.length; i++) embedding[i] /= norm;
        }
        return embedding;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) return 0.0;
        double dotProduct = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0 ? 0 : dotProduct / denom;
    }

    private boolean matchesMetadataFilters(MemoryItem item, Map<String, String> filters) {
        if (filters == null || filters.isEmpty()) return true;
        Map<String, Object> meta = item.getMetadata();
        if (meta == null) return false;
        return filters.entrySet().stream()
                .allMatch(entry -> entry.getValue().equals(meta.get(entry.getKey())));
    }
}