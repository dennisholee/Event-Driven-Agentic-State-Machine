package com.edasm.action.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "edasm.topics")
public class EdasmTopicsProperties {

    private String actionCommandsTopic = "edasm.actions.commands";
    private String actionObservationsTopic = "edasm.actions.observations";
    private String dlqTopic = "edasm.dlq";

    public String getActionCommandsTopic() { return actionCommandsTopic; }
    public void setActionCommandsTopic(String actionCommandsTopic) { this.actionCommandsTopic = actionCommandsTopic; }

    public String getActionObservationsTopic() { return actionObservationsTopic; }
    public void setActionObservationsTopic(String actionObservationsTopic) { this.actionObservationsTopic = actionObservationsTopic; }

    public String getDlqTopic() { return dlqTopic; }
    public void setDlqTopic(String dlqTopic) { this.dlqTopic = dlqTopic; }
}