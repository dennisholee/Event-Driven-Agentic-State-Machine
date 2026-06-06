package com.edasm.context.service;

import com.edasm.common.policy.ContextItem;
import com.edasm.common.policy.TokenBudgetPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ContextAssemblyService {

    private static final Logger log = LoggerFactory.getLogger(ContextAssemblyService.class);

    private final TokenBudgetPolicy tokenBudgetPolicy;

    public ContextAssemblyService(TokenBudgetPolicy tokenBudgetPolicy) {
        this.tokenBudgetPolicy = tokenBudgetPolicy;
    }

    public String assembleContext(List<ContextItem> candidates) {
        List<ContextItem> sorted = candidates.stream()
                .sorted(Comparator.comparingDouble(ContextItem::getRelevanceScore).reversed()
                        .thenComparing(ContextItem::getId))
                .collect(Collectors.toList());

        List<ContextItem> included = new ArrayList<>();
        long totalTokens = 0;
        long maxTokens = tokenBudgetPolicy.getMaxPromptTokens();

        for (ContextItem item : sorted) {
            if (totalTokens + item.getTokenCount() <= maxTokens) {
                included.add(item);
                totalTokens += item.getTokenCount();
            } else {
                log.debug("Exceeded token budget at item id={} score={}", item.getId(), item.getRelevanceScore());
                break;
            }
        }

        log.info("Assembled context from {}/{} items using {} tokens (budget={})",
                included.size(), candidates.size(), totalTokens, maxTokens);

        return included.stream()
                .map(ContextItem::getContent)
                .collect(Collectors.joining("\n"));
    }
}