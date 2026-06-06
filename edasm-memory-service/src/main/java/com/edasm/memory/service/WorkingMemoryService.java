package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;

import java.util.List;
import java.util.Map;

/**
 * Base working memory service. Extended by InMemoryWorkingMemoryService and RedisWorkingMemoryService.
 * Per FR-009: maintain working memory for immediate context with TTL and pinned keys.
 */
public abstract class WorkingMemoryService {

    public abstract MemoryItem store(String sessionId, String content, Map<String, Object> metadata, long ttlSeconds);

    public abstract MemoryItem get(String sessionId, String itemId);

    public abstract boolean delete(String sessionId, String itemId);

    public abstract List<MemoryItem> listBySession(String sessionId);
}