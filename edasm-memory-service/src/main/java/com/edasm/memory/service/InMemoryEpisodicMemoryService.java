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
 * In-memory episodic memory service (default backend).
 * Per FR-010: persist episodic interaction history (append-only, session-queryable).
 */
public class InMemoryEpisodicMemoryService extends EpisodicMemoryService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryEpisodicMemoryService.class);

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<MemoryItem>> store = new ConcurrentHashMap<>();

    @Override
    public MemoryItem append(String sessionId, String eventType, String content, Map<String, Object> metadata) {
        String id = UUID.randomUUID().toString();
        List<MemoryItem> items = store.computeIfAbsent(sessionId, k -> new CopyOnWriteArrayList<>());
        long sequenceNumber = items.size() + 1;

        MemoryItem item = new MemoryItem(id, sessionId, eventType, content, Instant.now(), metadata);
        item.setSequenceNumber(sequenceNumber);
        items.add(item);

        log.info("Appended episodic record sessionId={} seq={} type={}", sessionId, sequenceNumber, eventType);
        return item;
    }

    @Override
    public List<MemoryItem> getBySession(String sessionId, int page, int size) {
        List<MemoryItem> items = store.getOrDefault(sessionId, new CopyOnWriteArrayList<>());
        int start = (page - 1) * size;
        int end = Math.min(start + size, items.size());
        if (start >= items.size()) return List.of();
        return items.subList(start, end);
    }

    @Override
    public List<MemoryItem> getBySessionAndTimeRange(String sessionId, Instant startTime, Instant endTime) {
        return store.getOrDefault(sessionId, new CopyOnWriteArrayList<>())
                .stream()
                .filter(item -> !item.getTimestamp().isBefore(startTime) && !item.getTimestamp().isAfter(endTime))
                .collect(Collectors.toList());
    }

    @Override
    public long countBySession(String sessionId) {
        return store.getOrDefault(sessionId, new CopyOnWriteArrayList<>()).size();
    }
}