package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * In-memory working memory service (default backend).
 * Per FR-009: maintain working memory for immediate context.
 */
public class InMemoryWorkingMemoryService extends WorkingMemoryService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryWorkingMemoryService.class);

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<MemoryItem>> store = new ConcurrentHashMap<>();

    @Override
    public MemoryItem store(String sessionId, String content, Map<String, Object> metadata, long ttlSeconds) {
        String id = UUID.randomUUID().toString();
        MemoryItem item = new MemoryItem(id, sessionId, null, content, Instant.now(), metadata);
        store.computeIfAbsent(sessionId, k -> new CopyOnWriteArrayList<>()).add(item);
        log.info("Stored working memory item sessionId={} itemId={} ttl={}s", sessionId, id, ttlSeconds);
        return item;
    }

    @Override
    public MemoryItem get(String sessionId, String itemId) {
        List<MemoryItem> items = store.get(sessionId);
        if (items == null) return null;
        return items.stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean delete(String sessionId, String itemId) {
        List<MemoryItem> items = store.get(sessionId);
        if (items == null) return false;
        boolean removed = items.removeIf(item -> item.getId().equals(itemId));
        if (removed) {
            log.info("Deleted working memory item sessionId={} itemId={}", sessionId, itemId);
        }
        return removed;
    }

    @Override
    public List<MemoryItem> listBySession(String sessionId) {
        return store.getOrDefault(sessionId, new CopyOnWriteArrayList<>())
                .stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .collect(Collectors.toList());
    }
}