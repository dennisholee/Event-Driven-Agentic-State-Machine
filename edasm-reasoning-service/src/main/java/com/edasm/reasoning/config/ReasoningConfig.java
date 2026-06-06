package com.edasm.reasoning.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class ReasoningConfig {

    private static final Logger log = LoggerFactory.getLogger(ReasoningConfig.class);

    private final EdasmTopicsProperties topicsProperties;

    public ReasoningConfig(EdasmTopicsProperties topicsProperties) {
        this.topicsProperties = topicsProperties;
    }

    @Bean
    @ConditionalOnProperty(value = "edasm.kafka.create-topics", havingValue = "true", matchIfMissing = false)
    public NewTopic reasoningRequestsTopic() {
        log.info("Creating topic: {}", topicsProperties.getReasoningRequestsTopic());
        return TopicBuilder.name(topicsProperties.getReasoningRequestsTopic())
                .partitions(12)
                .replicas(1)
                .build();
    }

    @Bean
    @ConditionalOnProperty(value = "edasm.kafka.create-topics", havingValue = "true", matchIfMissing = false)
    public NewTopic reasoningResponsesTopic() {
        log.info("Creating topic: {}", topicsProperties.getReasoningResponsesTopic());
        return TopicBuilder.name(topicsProperties.getReasoningResponsesTopic())
                .partitions(12)
                .replicas(1)
                .build();
    }

    @Bean
    @ConditionalOnProperty(value = "edasm.kafka.create-topics", havingValue = "true", matchIfMissing = false)
    public NewTopic contextEventsTopic() {
        log.info("Creating topic: {}", topicsProperties.getContextEventsTopic());
        return TopicBuilder.name(topicsProperties.getContextEventsTopic())
                .partitions(12)
                .replicas(1)
                .build();
    }
}