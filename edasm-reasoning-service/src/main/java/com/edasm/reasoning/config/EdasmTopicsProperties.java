package com.edasm.reasoning.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "edasm.topics")
public class EdasmTopicsProperties {

    private String contextEventsTopic = "edasm.context.events";
    private String reasoningRequestsTopic = "edasm.reasoning.requests";
    private String reasoningResponsesTopic = "edasm.reasoning.responses";
    private String actionCommandsTopic = "edasm.actions.commands";
    private String reflectionRequestsTopic = "edasm.reflection.requests";
    private String dlqTopic = "edasm.dlq";

    public String getContextEventsTopic() { return contextEventsTopic; }
    public void setContextEventsTopic(String contextEventsTopic) { this.contextEventsTopic = contextEventsTopic; }

    public String getReasoningRequestsTopic() { return reasoningRequestsTopic; }
    public void setReasoningRequestsTopic(String reasoningRequestsTopic) { this.reasoningRequestsTopic = reasoningRequestsTopic; }

    public String getReasoningResponsesTopic() { return reasoningResponsesTopic; }
    public void setReasoningResponsesTopic(String reasoningResponsesTopic) { this.reasoningResponsesTopic = reasoningResponsesTopic; }

    public String getActionCommandsTopic() { return actionCommandsTopic; }
    public void setActionCommandsTopic(String actionCommandsTopic) { this.actionCommandsTopic = actionCommandsTopic; }

    public String getReflectionRequestsTopic() { return reflectionRequestsTopic; }
    public void setReflectionRequestsTopic(String reflectionRequestsTopic) { this.reflectionRequestsTopic = reflectionRequestsTopic; }

    public String getDlqTopic() { return dlqTopic; }
    public void setDlqTopic(String dlqTopic) { this.dlqTopic = dlqTopic; }
}