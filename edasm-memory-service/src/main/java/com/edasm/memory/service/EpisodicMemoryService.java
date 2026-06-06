package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Base episodic memory service. Extended by InMemoryEpisodicMemoryService and JdbcEpisodicMemoryService.
 * Per FR-010: persist episodic interaction history (append-only, session-queryable).
 */
public abstract class EpisodicMemoryService {

    protected static final Logger log = LoggerFactory.getLogger(EpisodicMemoryService.class);

    public abstract MemoryItem append(String sessionId, String eventType, String content, Map<String, Object> metadata);

    public abstract List<MemoryItem> getBySession(String sessionId, int page, int size);

    public abstract List<MemoryItem> getBySessionAndTimeRange(String sessionId, Instant startTime, Instant endTime);

    public abstract long countBySession(String sessionId);
}