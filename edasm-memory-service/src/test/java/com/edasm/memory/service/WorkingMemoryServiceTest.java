package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorkingMemoryServiceTest {

    private WorkingMemoryService workingMemoryService;

    @BeforeEach
    void setUp() {
        workingMemoryService = new InMemoryWorkingMemoryService();
    }

    @Test
    void shouldStoreAndRetrieveItem() {
        MemoryItem item = workingMemoryService.store("session-1", "test content", Map.of("key", "value"), 3600);
        assertNotNull(item.getId());
        assertEquals("session-1", item.getSessionId());

        MemoryItem retrieved = workingMemoryService.get("session-1", item.getId());
        assertNotNull(retrieved);
        assertEquals(item.getId(), retrieved.getId());
    }

    @Test
    void shouldReturnNullForNonExistentItem() {
        assertNull(workingMemoryService.get("session-1", "nonexistent"));
    }

    @Test
    void shouldDeleteItem() {
        MemoryItem item = workingMemoryService.store("session-1", "content", Map.of(), 3600);
        assertTrue(workingMemoryService.delete("session-1", item.getId()));
        assertNull(workingMemoryService.get("session-1", item.getId()));
    }

    @Test
    void shouldListItemsBySession() {
        workingMemoryService.store("session-1", "first", Map.of(), 3600);
        workingMemoryService.store("session-1", "second", Map.of(), 3600);
        List<MemoryItem> items = workingMemoryService.listBySession("session-1");
        assertEquals(2, items.size());
    }

    @Test
    void shouldReturnEmptyListForUnknownSession() {
        assertTrue(workingMemoryService.listBySession("unknown").isEmpty());
    }
}