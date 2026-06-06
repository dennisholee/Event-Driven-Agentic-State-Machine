package com.edasm.ingress.service;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.ingress.config.EdasmTopicsProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class EventPublisherService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EdasmTopicsProperties topicsProperties;

    public EventPublisherService(KafkaTemplate<String, Object> kafkaTemplate,
                                  EdasmTopicsProperties topicsProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicsProperties = topicsProperties;
    }

    public String publish(CanonicalEventEnvelope envelope) {
        String topic = topicsProperties.getIngressEventsTopic();
        kafkaTemplate.send(topic, envelope.getSessionId(), envelope);
        return topic;
    }
}
