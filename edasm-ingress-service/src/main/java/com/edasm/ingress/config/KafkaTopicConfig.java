package com.edasm.ingress.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConditionalOnProperty(name = "edasm.topics.auto-create", havingValue = "true", matchIfMissing = true)
public class KafkaTopicConfig {

    @Bean
    public List<NewTopic> edasmTopics() {
        return List.of(
                new NewTopic("ingress-events", 48, (short) 1),
                new NewTopic("state-transitions", 48, (short) 1),
                new NewTopic("action-commands", 48, (short) 1),
                new NewTopic("action-observations", 48, (short) 1),
                new NewTopic("dlq", 48, (short) 1),
                new NewTopic("memory.summarization", 48, (short) 1),
                new NewTopic("reflection.requests", 48, (short) 1)
        );
    }
}
