package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * JDBC-backed episodic memory service using PostgreSQL.
 * Stores append-only interaction history per session.
 * Per FR-010: persist episodic interaction history (append-only, session-queryable).
 */
@Service
@ConditionalOnProperty(name = "edasm.memory.episodic.backend", havingValue = "postgres", matchIfMissing = false)
public class JdbcEpisodicMemoryService extends EpisodicMemoryService {

    private static final Logger log = LoggerFactory.getLogger(JdbcEpisodicMemoryService.class);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcEpisodicMemoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public MemoryItem append(String sessionId, String eventType, String content, Map<String, Object> metadata) {
        String id = UUID.randomUUID().toString();
        Instant now = Instant.now();

        // Get next sequence number
        Long maxSeq = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(sequence_number), 0) + 1 FROM episodic_memory WHERE session_id = ?",
                Long.class, sessionId);
        long sequenceNumber = maxSeq != null ? maxSeq : 1L;

        String metadataJson;
        try {
            metadataJson = objectMapper.writeValueAsString(metadata != null ? metadata : Map.of());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize metadata: {}", e.getMessage());
            metadataJson = "{}";
        }

        jdbcTemplate.update(
                "INSERT INTO episodic_memory (id, session_id, event_type, content, timestamp, sequence_number, metadata) VALUES (?, ?, ?, ?, ?, ?, ?::jsonb)",
                id, sessionId, eventType, content, Timestamp.from(now), sequenceNumber, metadataJson);

        MemoryItem item = new MemoryItem(id, sessionId, eventType, content, now, metadata);
        item.setSequenceNumber(sequenceNumber);

        log.info("Appended episodic record to PostgreSQL sessionId={} seq={} type={}", sessionId, sequenceNumber, eventType);
        return item;
    }

    @Override
    public List<MemoryItem> getBySession(String sessionId, int page, int size) {
        int offset = (page - 1) * size;
        return jdbcTemplate.query(
                "SELECT id, session_id, event_type, content, timestamp, sequence_number, metadata FROM episodic_memory WHERE session_id = ? ORDER BY sequence_number ASC LIMIT ? OFFSET ?",
                this::mapRow, sessionId, size, offset);
    }

    @Override
    public List<MemoryItem> getBySessionAndTimeRange(String sessionId, Instant startTime, Instant endTime) {
        return jdbcTemplate.query(
                "SELECT id, session_id, event_type, content, timestamp, sequence_number, metadata FROM episodic_memory WHERE session_id = ? AND timestamp >= ? AND timestamp <= ? ORDER BY sequence_number ASC",
                this::mapRow, sessionId, Timestamp.from(startTime), Timestamp.from(endTime));
    }

    @Override
    public long countBySession(String sessionId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM episodic_memory WHERE session_id = ?", Long.class, sessionId);
        return count != null ? count : 0L;
    }

    private MemoryItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        MemoryItem item = new MemoryItem();
        item.setId(rs.getString("id"));
        item.setSessionId(rs.getString("session_id"));
        item.setEventType(rs.getString("event_type"));
        item.setContent(rs.getString("content"));
        item.setTimestamp(rs.getTimestamp("timestamp").toInstant());
        item.setSequenceNumber(rs.getLong("sequence_number"));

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