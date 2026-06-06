package com.edasm.memory.config;

import com.edasm.memory.service.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class MemoryConfig {

    @Value("${edasm.memory.working.default-ttl-seconds:3600}")
    private long workingMemoryDefaultTtl;

    @Value("${edasm.memory.episodic.max-results:100}")
    private int episodicMaxResults;

    @Value("${edasm.memory.semantic.default-topk:10}")
    private int semanticDefaultTopK;

    public long getWorkingMemoryDefaultTtl() { return workingMemoryDefaultTtl; }
    public int getEpisodicMaxResults() { return episodicMaxResults; }
    public int getSemanticDefaultTopK() { return semanticDefaultTopK; }

    @Bean
    @ConditionalOnProperty(name = "edasm.memory.working.backend", havingValue = "redis", matchIfMissing = false)
    public WorkingMemoryService redisWorkingMemoryService(org.springframework.data.redis.core.StringRedisTemplate redisTemplate) {
        return new RedisWorkingMemoryService(redisTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(WorkingMemoryService.class)
    public WorkingMemoryService inMemoryWorkingMemoryService() {
        return new InMemoryWorkingMemoryService();
    }

    @Bean
    @ConditionalOnProperty(name = "edasm.memory.episodic.backend", havingValue = "postgres", matchIfMissing = false)
    public EpisodicMemoryService jdbcEpisodicMemoryService(JdbcTemplate jdbcTemplate) {
        return new JdbcEpisodicMemoryService(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(EpisodicMemoryService.class)
    public EpisodicMemoryService inMemoryEpisodicMemoryService() {
        return new InMemoryEpisodicMemoryService();
    }

    @Bean
    @ConditionalOnProperty(name = "edasm.memory.semantic.backend", havingValue = "postgres", matchIfMissing = false)
    public SemanticMemoryService jdbcSemanticMemoryService(JdbcTemplate jdbcTemplate) {
        return new JdbcSemanticMemoryService(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(SemanticMemoryService.class)
    public SemanticMemoryService inMemorySemanticMemoryService() {
        return new InMemorySemanticMemoryService();
    }
}