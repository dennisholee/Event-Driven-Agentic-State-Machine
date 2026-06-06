package com.edasm.context.service;

import com.edasm.common.policy.ContextItem;
import com.edasm.common.policy.TokenBudgetPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContextAssemblyServiceTest {

    private ContextAssemblyService contextAssemblyService;
    private TokenBudgetPolicy tokenBudgetPolicy;

    @BeforeEach
    void setUp() {
        tokenBudgetPolicy = new TokenBudgetPolicy(100);
        contextAssemblyService = new ContextAssemblyService(tokenBudgetPolicy);
    }

    @Test
    void shouldAssembleContextWithinTokenBudget() {
        List<ContextItem> candidates = List.of(
                new ContextItem("1", "High priority content", 9.0, 30, Map.of()),
                new ContextItem("2", "Medium priority content", 7.0, 30, Map.of()),
                new ContextItem("3", "Low priority content", 3.0, 50, Map.of())
        );
        String context = contextAssemblyService.assembleContext(candidates);
        assertTrue(context.contains("High priority content"));
        assertTrue(context.contains("Medium priority content"));
        assertFalse(context.contains("Low priority content"));
    }

    @Test
    void shouldIncludeHighRelevanceItemsFirst() {
        List<ContextItem> candidates = List.of(
                new ContextItem("1", "Low priority", 3.0, 40, Map.of()),
                new ContextItem("2", "High priority", 9.5, 40, Map.of()),
                new ContextItem("3", "Medium priority", 7.0, 40, Map.of())
        );
        String context = contextAssemblyService.assembleContext(candidates);
        assertTrue(context.contains("High priority"));
        assertTrue(context.contains("Medium priority"));
        assertFalse(context.contains("Low priority"));
    }

    @Test
    void shouldRespectEmptyCandidates() {
        assertEquals("", contextAssemblyService.assembleContext(List.of()));
    }

    @Test
    void shouldBeDeterministicForSameInput() {
        List<ContextItem> candidates = List.of(
                new ContextItem("1", "Content A", 8.0, 20, Map.of()),
                new ContextItem("2", "Content B", 8.0, 20, Map.of()),
                new ContextItem("3", "Content C", 8.0, 20, Map.of())
        );
        String context1 = contextAssemblyService.assembleContext(candidates);
        String context2 = contextAssemblyService.assembleContext(candidates);
        assertEquals(context1, context2);
    }

    @Test
    void shouldNeverExceedTokenBudget() {
        List<ContextItem> candidates = List.of(
                new ContextItem("1", "A", 9.0, 30, Map.of()),
                new ContextItem("2", "B", 8.5, 30, Map.of()),
                new ContextItem("3", "C", 8.0, 30, Map.of()),
                new ContextItem("4", "D", 7.5, 30, Map.of())
        );
        contextAssemblyService.assembleContext(candidates);
    }
}