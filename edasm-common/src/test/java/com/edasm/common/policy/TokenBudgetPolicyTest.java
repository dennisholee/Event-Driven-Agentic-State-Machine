package com.edasm.common.policy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenBudgetPolicyTest {

    private final TokenBudgetPolicy policy = new TokenBudgetPolicy(4096);

    @Test
    void shouldReturnConfiguredMaxTokens() {
        assertEquals(4096, policy.getMaxPromptTokens());
    }

    @Test
    void shouldComputeRelevanceScore() {
        double score = TokenBudgetPolicy.computeRelevanceScore(0.8, 0.7, 0.6, 0.5);
        double expected = 0.40 * 0.8 + 0.30 * 0.7 + 0.20 * 0.6 + 0.10 * 0.5;
        assertEquals(expected, score, 0.001);
    }

    @Test
    void shouldClampRelevanceScoreToUpperBound() {
        double score = TokenBudgetPolicy.computeRelevanceScore(2.0, 2.0, 2.0, 2.0);
        assertEquals(1.0, score, 0.001);
    }

    @Test
    void shouldClampRelevanceScoreToLowerBound() {
        double score = TokenBudgetPolicy.computeRelevanceScore(-1.0, -1.0, -1.0, -1.0);
        assertEquals(0.0, score, 0.001);
    }

    @Test
    void shouldIncludeHighScoreInWorkingMemory() {
        assertTrue(TokenBudgetPolicy.shouldIncludeInWorkingMemory(8.5));
        assertFalse(TokenBudgetPolicy.shouldIncludeInWorkingMemory(7.9));
        assertTrue(TokenBudgetPolicy.shouldIncludeInWorkingMemory(8.0));
    }

    @Test
    void shouldIncludeMediumScoreOnDemand() {
        assertTrue(TokenBudgetPolicy.shouldIncludeOnDemand(6.0));
        assertTrue(TokenBudgetPolicy.shouldIncludeOnDemand(5.0));
        assertFalse(TokenBudgetPolicy.shouldIncludeOnDemand(4.9));
    }

    @Test
    void shouldComputeZeroScoreForZeroDimensions() {
        assertEquals(0.0, TokenBudgetPolicy.computeRelevanceScore(0, 0, 0, 0), 0.001);
    }

    @Test
    void shouldComputePerfectScoreForPerfectDimensions() {
        assertEquals(1.0, TokenBudgetPolicy.computeRelevanceScore(1, 1, 1, 1), 0.001);
    }
}