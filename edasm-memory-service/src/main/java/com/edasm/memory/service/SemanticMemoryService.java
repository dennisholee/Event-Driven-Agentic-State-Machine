package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchResult;

import java.util.List;
import java.util.Map;

/**
 * Base semantic memory service. Extended by InMemorySemanticMemoryService and JdbcSemanticMemoryService.
 * Per FR-011: maintain semantic memory for long-term retrieval via vector search.
 */
public abstract class SemanticMemoryService {

    public abstract MemoryItem index(String sessionId, String content, Map<String, Object> metadata);

    public abstract MemorySearchResult search(String query, String sessionId, int topK, Map<String, String> metadataFilters);

    public abstract List<MemoryItem> searchByMetadata(String sessionId, Map<String, String> filters);
}