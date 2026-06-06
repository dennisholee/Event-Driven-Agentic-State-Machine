package com.edasm.common.policy;

/**
 * Policy for managing token budget and relevance scoring in the state machine.
 * Defines weighting constants for relevance computation and threshold values
 * for determining whether content should be included in working memory or
 * included on demand.
 */
public class TokenBudgetPolicy {

    /** Weight for semantic relevance scoring. */
    public static final double WEIGHT_SEMANTIC = 0.40;

    /** Weight for recency relevance scoring. */
    public static final double WEIGHT_RECENCY = 0.30;

    /** Weight for goal alignment relevance scoring. */
    public static final double WEIGHT_GOAL_ALIGNMENT = 0.20;

    /** Weight for tool criticality relevance scoring. */
    public static final double WEIGHT_TOOL_CRITICALITY = 0.10;

    /** Minimum score threshold for inclusion in working memory. */
    public static final double INCLUDE_WORKING_MEMORY_THRESHOLD = 8.0;

    /** Minimum score threshold for inclusion on demand. */
    public static final double INCLUDE_ON_DEMAND_THRESHOLD = 5.0;

    private final long maxPromptTokens;

    public TokenBudgetPolicy(long maxPromptTokens) {
        this.maxPromptTokens = maxPromptTokens;
    }

    public long getMaxPromptTokens() {
        return maxPromptTokens;
    }

    /**
     * Computes a relevance score based on the provided weighted dimensions.
     * The result is clamped to the range [0.0, 1.0].
     *
     * @param semantic        the semantic relevance value
     * @param recency         the recency relevance value
     * @param goalAlignment   the goal alignment relevance value
     * @param toolCriticality the tool criticality relevance value
     * @return the computed relevance score clamped between 0.0 and 1.0
     */
    public static double computeRelevanceScore(double semantic,
                                               double recency,
                                               double goalAlignment,
                                               double toolCriticality) {
        double score = WEIGHT_SEMANTIC * semantic
                + WEIGHT_RECENCY * recency
                + WEIGHT_GOAL_ALIGNMENT * goalAlignment
                + WEIGHT_TOOL_CRITICALITY * toolCriticality;
        return clamp(score, 0.0, 1.0);
    }

    /**
     * Determines whether content with the given relevance score should be
     * included in working memory.
     *
     * @param score the relevance score
     * @return true if the score meets or exceeds the working memory threshold
     */
    public static boolean shouldIncludeInWorkingMemory(double score) {
        return score >= INCLUDE_WORKING_MEMORY_THRESHOLD;
    }

    /**
     * Determines whether content with the given relevance score should be
     * included on demand.
     *
     * @param score the relevance score
     * @return true if the score meets or exceeds the on-demand threshold
     */
    public static boolean shouldIncludeOnDemand(double score) {
        return score >= INCLUDE_ON_DEMAND_THRESHOLD;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
