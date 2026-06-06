package com.edasm.memory.integration;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.service.RedisWorkingMemoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for RedisWorkingMemoryService using Testcontainers Redis.
 * Per FR-009: maintain working memory for immediate context with TTL and pinned keys.
 */
@Testcontainers
@Tag("integration")
class RedisWorkingMemoryServiceIntegrationTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    private RedisWorkingMemoryService service;

    @BeforeEach
    void setUp() {
        String host = redis.getHost();
        int port = redis.getMappedPort(6379);

        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(host, port);
        LettuceConnectionFactory connectionFactory = new LettuceConnectionFactory(config);
        connectionFactory.afterPropertiesSet();

        StringRedisTemplate redisTemplate = new StringRedisTemplate(connectionFactory);
        redisTemplate.afterPropertiesSet();

        service = new RedisWorkingMemoryService(redisTemplate);

        // Clean all keys before each test
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
    }

    @Test
    void shouldStoreAndRetrieveItem() {
        MemoryItem item = service.store("session-1", "test content", Map.of("key", "value"), 3600);
        assertNotNull(item.getId());
        assertEquals("session-1", item.getSessionId());

        MemoryItem retrieved = service.get("session-1", item.getId());
        assertNotNull(retrieved);
        assertEquals(item.getId(), retrieved.getId());
        assertEquals("test content", retrieved.getContent());
        assertEquals("value", retrieved.getMetadata().get("key"));
    }

    @Test
    void shouldReturnNullForNonExistentItem() {
        assertNull(service.get("session-1", "nonexistent"));
    }

    @Test
    void shouldDeleteItem() {
        MemoryItem item = service.store("session-1", "content", Map.of(), 3600);
        assertTrue(service.delete("session-1", item.getId()));
        assertNull(service.get("session-1", item.getId()));
    }

    @Test
    void shouldListItemsBySession() {
        service.store("session-1", "first", Map.of(), 3600);
        service.store("session-1", "second", Map.of(), 3600);
        List<MemoryItem> items = service.listBySession("session-1");
        assertEquals(2, items.size());
    }

    @Test
    void shouldReturnEmptyListForUnknownSession() {
        assertTrue(service.listBySession("unknown").isEmpty());
    }

    @Test
    void shouldRespectTtlExpiration() throws InterruptedException {
        // Store with a very short TTL
        MemoryItem item = service.store("session-1", "short-lived", Map.of(), 1);
        assertNotNull(service.get("session-1", item.getId()));

        // Wait for TTL to expire
        Thread.sleep(1500);

        assertNull(service.get("session-1", item.getId()));
    }
}