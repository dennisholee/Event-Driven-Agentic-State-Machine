package com.edasm.memory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "edasm.topics")
public class MemoryTopicsProperties {

    private String summarizationTopic;
    private String reflectionTopic;
    private String stateTransitionsTopic;

    public String getSummarizationTopic() {
        return summarizationTopic;
    }

    public void setSummarizationTopic(String summarizationTopic) {
        this.summarizationTopic = summarizationTopic;
    }

    public String getReflectionTopic() {
        return reflectionTopic;
    }

    public void setReflectionTopic(String reflectionTopic) {
        this.reflectionTopic = reflectionTopic;
    }

    public String getStateTransitionsTopic() {
        return stateTransitionsTopic;
    }

    public void setStateTransitionsTopic(String stateTransitionsTopic) {
        this.stateTransitionsTopic = stateTransitionsTopic;
    }
}