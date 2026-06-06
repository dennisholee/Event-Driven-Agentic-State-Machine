package com.edasm.common.policy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContextItemTest {

    @Test
    void shouldCreateContextItem() {
        ContextItem item = new ContextItem("id-1", "test content", 8.5, 100, Map.of("source", "episodic"));

        assertEquals("id-1", item.getId());
        assertEquals("test content", item.getContent());
        assertEquals(8.5, item.getRelevanceScore());
        assertEquals(100, item.getTokenCount());
        assertEquals("episodic", item.getMetadata().get("source"));
    }

    @Test
    void shouldAcceptEmptyMetadata() {
        ContextItem item = new ContextItem("id-2", "content", 5.0, 50, Map.of());
        assertTrue(item.getMetadata().isEmpty());
    }
}