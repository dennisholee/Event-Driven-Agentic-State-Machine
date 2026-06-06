package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EpisodicMemoryServiceTest {

    private EpisodicMemoryService episodicMemoryService;

    @BeforeEach
    void setUp() {
        episodicMemoryService = new InMemoryEpisodicMemoryService();
    }

    @Test
    void shouldAppendAndRetrieveRecords() {
        MemoryItem item = episodicMemoryService.append("session-1", "user.message", "hello", Map.of());
        assertEquals("session-1", item.getSessionId());
        assertEquals(1L, item.getSequenceNumber());
        assertEquals("user.message", item.getEventType());
    }

    @Test
    void shouldAutoIncrementSequenceNumber() {
        episodicMemoryService.append("session-1", "msg.1", "first", Map.of());
        episodicMemoryService.append("session-1", "msg.2", "second", Map.of());
        MemoryItem third = episodicMemoryService.append("session-1", "msg.3", "third", Map.of());
        assertEquals(3L, third.getSequenceNumber());
    }

    @Test
    void shouldPaginateResults() {
        for (int i = 1; i <= 10; i++) {
            episodicMemoryService.append("session-1", "msg", "item-" + i, Map.of());
        }
        List<MemoryItem> page1 = episodicMemoryService.getBySession("session-1", 1, 3);
        assertEquals(3, page1.size());
        List<MemoryItem> page4 = episodicMemoryService.getBySession("session-1", 4, 3);
        assertEquals(1, page4.size());
    }

    @Test
    void shouldCountBySession() {
        episodicMemoryService.append("session-1", "msg", "a", Map.of());
        episodicMemoryService.append("session-1", "msg", "b", Map.of());
        assertEquals(2, episodicMemoryService.countBySession("session-1"));
        assertEquals(0, episodicMemoryService.countBySession("other"));
    }

    @Test
    void shouldQueryByTimeRange() {
        MemoryItem item1 = episodicMemoryService.append("session-1", "msg", "early", Map.of());
        Instant mid = Instant.now();
        MemoryItem item2 = episodicMemoryService.append("session-1", "msg", "late", Map.of());
        Instant after = Instant.now().plusSeconds(1);

        List<MemoryItem> results = episodicMemoryService.getBySessionAndTimeRange("session-1", mid, after);
        assertEquals(1, results.size());
        assertEquals("late", results.get(0).getContent());
    }
}