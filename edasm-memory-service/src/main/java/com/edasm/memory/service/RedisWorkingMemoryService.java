package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Redis-backed working memory implementation.
 * Stores session context as Redis hashes with TTL-based eviction.
 * Per FR-009: maintain working memory for immediate context with TTL and pinned keys.
 */
@Service
@ConditionalOnProperty(name = "edasm.memory.working.backend", havingValue = "redis", matchIfMissing = false)
public class RedisWorkingMemoryService extends WorkingMemoryService {

    private static final Logger log = LoggerFactory.getLogger(RedisWorkingMemoryService.class);
    private static final String KEY_PREFIX = "wm:";
    private static final String SESSION_INDEX_KEY = "wm:sessions";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisWorkingMemoryService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public MemoryItem store(String sessionId, String content, Map<String, Object> metadata, long ttlSeconds) {
        String id = UUID.randomUUID().toString();
        String itemKey = itemKey(sessionId, id);
        String sessionKey = sessionKey(sessionId);

        MemoryItem item = new MemoryItem(id, sessionId, null, content, Instant.now(), metadata);

        try {
            String json = objectMapper.writeValueAsString(item);
            redisTemplate.opsForHash().put(sessionKey, id, json);
            redisTemplate.expire(sessionKey, ttlSeconds, TimeUnit.SECONDS);
            redisTemplate.opsForSet().add(SESSION_INDEX_KEY, sessionId);

            log.info("Stored working memory in Redis sessionId={} itemId={} ttl={}s", sessionId, id, ttlSeconds);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize MemoryItem for sessionId={}: {}", sessionId, e.getMessage());
        }

        return item;
    }

    @Override
    public MemoryItem get(String sessionId, String itemId) {
        String sessionKey = sessionKey(sessionId);
        String json = (String) redisTemplate.opsForHash().get(sessionKey, itemId);
        if (json == null) return null;
        try {
            return objectMapper.readValue(json, MemoryItem.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize MemoryItem for sessionId={} itemId={}: {}", sessionId, itemId, e.getMessage());
            return null;
        }
    }

    @Override
    public boolean delete(String sessionId, String itemId) {
        String sessionKey = sessionKey(sessionId);
        Long removed = redisTemplate.opsForHash().delete(sessionKey, itemId);
        boolean deleted = removed != null && removed > 0;
        if (deleted) {
            log.info("Deleted working memory item from Redis sessionId={} itemId={}", sessionId, itemId);
        }
        return deleted;
    }

    @Override
    public List<MemoryItem> listBySession(String sessionId) {
        String sessionKey = sessionKey(sessionId);
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(sessionKey);
        if (entries.isEmpty()) return List.of();

        return entries.values().stream()
                .map(v -> {
                    try {
                        return objectMapper.readValue((String) v, MemoryItem.class);
                    } catch (JsonProcessingException e) {
                        log.error("Failed to deserialize MemoryItem: {}", e.getMessage());
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .collect(Collectors.toList());
    }

    private String sessionKey(String sessionId) {
        return KEY_PREFIX + sessionId;
    }

    private String itemKey(String sessionId, String itemId) {
        return sessionKey(sessionId) + ":" + itemId;
    }
}