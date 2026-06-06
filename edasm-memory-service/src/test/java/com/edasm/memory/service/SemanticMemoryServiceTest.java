package com.edasm.memory.service;

import com.edasm.memory.model.MemoryItem;
import com.edasm.memory.model.MemorySearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SemanticMemoryServiceTest {

    private SemanticMemoryService semanticMemoryService;

    @BeforeEach
    void setUp() {
        semanticMemoryService = new InMemorySemanticMemoryService();
    }

    @Test
    void shouldIndexAndSearchItems() {
        semanticMemoryService.index("session-1", "customer complaint about order", Map.of("type", "complaint"));
        semanticMemoryService.index("session-1", "order status update request", Map.of("type", "inquiry"));
        semanticMemoryService.index("session-1", "product return request", Map.of("type", "return"));

        MemorySearchResult result = semanticMemoryService.search("order problem", "session-1", 5, null);
        assertEquals(3, result.getTotalCount());
        assertTrue(result.getItems().size() <= 3);
    }

    @Test
    void shouldFilterByMetadata() {
        semanticMemoryService.index("session-1", "refund request", Map.of("type", "refund", "priority", "high"));
        semanticMemoryService.index("session-1", "general question", Map.of("type", "inquiry", "priority", "low"));

        MemorySearchResult result = semanticMemoryService.search("question", "session-1", 5,
                Map.of("priority", "low"));
        assertEquals(1, result.getItems().size());
    }

    @Test
    void shouldSearchByMetadataOnly() {
        semanticMemoryService.index("session-1", "item a", Map.of("dept", "sales"));
        semanticMemoryService.index("session-1", "item b", Map.of("dept", "support"));

        List<MemoryItem> results = semanticMemoryService.searchByMetadata("session-1",
                Map.of("dept", "support"));
        assertEquals(1, results.size());
    }

    @Test
    void shouldReturnEmptyForNoMatch() {
        MemorySearchResult result = semanticMemoryService.search("nothing", "session-1", 5, null);
        assertEquals(0, result.getItems().size());
    }
}