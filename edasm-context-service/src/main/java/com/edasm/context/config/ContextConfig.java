package com.edasm.context.config;

import com.edasm.common.policy.TokenBudgetPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ContextConfig {

    @Value("${edasm.context.max-prompt-tokens:4096}")
    private long maxPromptTokens;

    @Bean
    public TokenBudgetPolicy tokenBudgetPolicy() {
        return new TokenBudgetPolicy(maxPromptTokens);
    }
}