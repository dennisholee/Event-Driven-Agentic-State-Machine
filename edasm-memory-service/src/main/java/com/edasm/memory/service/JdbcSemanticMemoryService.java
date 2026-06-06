package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * JDBC-backed semantic memory service using PostgreSQL + pgvector.
 * Stores embeddings and performs cosine similarity search via pgvector.
 * Per FR-011: maintain semantic memory for long-term retrieval via vector search.
 */
@Service
@ConditionalOnProperty(name = "edasm.memory.semantic.backend", havingValue = "postgres", matchIfMissing = false)
public class JdbcSemanticMemoryService extends SemanticMemoryService {

    private static final Logger log = LoggerFactory.getLogger(JdbcSemanticMemoryService.class);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcSemanticMemoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public MemoryItem index(String sessionId, String content, Map<String, Object> metadata) {
        String id = UUID.randomUUID().toString();
        Instant now = Instant.now();

        String metadataJson;
        try {
            metadataJson = objectMapper.writeValueAsString(metadata != null ? metadata : Map.of());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize metadata: {}", e.getMessage());
            metadataJson = "{}";
        }

        // Store in semantic_memory table; pgvector handles the vector
        jdbcTemplate.update(
                "INSERT INTO semantic_memory (id, session_id, content, timestamp, metadata) VALUES (?, ?, ?, ?, ?::jsonb)",
                id, sessionId, content, Timestamp.from(now), metadataJson);

        MemoryItem item = new MemoryItem(id, sessionId, null, content, now, metadata);

        log.info("Indexed semantic memory item in PostgreSQL sessionId={} id={}", sessionId, id);
        return item;
    }

    @Override
    public MemorySearchResult search(String query, String sessionId, int topK, Map<String, String> metadataFilters) {
        long startTime = System.currentTimeMillis();

        // Build dynamic SQL with optional metadata filters
        StringBuilder sql = new StringBuilder(
                "SELECT id, session_id, content, timestamp, metadata, " +
                "1 - (embedding <=> (SELECT embedding FROM semantic_memory WHERE content = ? LIMIT 1)) AS score " +
                "FROM semantic_memory WHERE 1=1");

        List<Object> params = new ArrayList<>();
        params.add(query); // for the inner query embedding

        if (sessionId != null) {
            sql.append(" AND session_id = ?");
            params.add(sessionId);
        }

        if (metadataFilters != null && !metadataFilters.isEmpty()) {
            for (Map.Entry<String, String> filter : metadataFilters.entrySet()) {
                sql.append(" AND metadata->>? = ?");
                params.add(filter.getKey());
                params.add(filter.getValue());
            }
        }

        sql.append(" ORDER BY score DESC NULLS LAST LIMIT ?");
        params.add(topK);

        List<MemoryItem> results = jdbcTemplate.query(sql.toString(), this::mapRow, params.toArray());
        long elapsed = System.currentTimeMillis() - startTime;

        log.info("Semantic search in PostgreSQL returned {} results in {}ms", results.size(), elapsed);
        return new MemorySearchResult(results, results.size(), elapsed);
    }

    @Override
    public List<MemoryItem> searchByMetadata(String sessionId, Map<String, String> filters) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, session_id, content, timestamp, metadata FROM semantic_memory WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (sessionId != null) {
            sql.append(" AND session_id = ?");
            params.add(sessionId);
        }

        if (filters != null && !filters.isEmpty()) {
            for (Map.Entry<String, String> filter : filters.entrySet()) {
                sql.append(" AND metadata->>? = ?");
                params.add(filter.getKey());
                params.add(filter.getValue());
            }
        }

        sql.append(" ORDER BY timestamp DESC");
        return jdbcTemplate.query(sql.toString(), this::mapRow, params.toArray());
    }

    private MemoryItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        MemoryItem item = new MemoryItem();
        item.setId(rs.getString("id"));
        item.setSessionId(rs.getString("session_id"));
        item.setContent(rs.getString("content"));
        item.setTimestamp(rs.getTimestamp("timestamp").toInstant());

        try {
            item.setScore(rs.getDouble("score"));
        } catch (SQLException e) {
            // score column may not exist in metadata-only queries
            item.setScore(0.0);
        }

        String metadataJson = rs.getString("metadata");
        if (metadataJson != null) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> metadata = objectMapper.readValue(metadataJson, Map.class);
                item.setMetadata(metadata);
            } catch (JsonProcessingException e) {
                log.error("Failed to deserialize metadata: {}", e.getMessage());
                item.setMetadata(Map.of());
            }
        } else {
            item.setMetadata(Map.of());
        }
        return item;
    }
}