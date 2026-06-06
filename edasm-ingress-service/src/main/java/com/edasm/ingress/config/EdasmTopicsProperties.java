package com.edasm.ingress.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConfigurationProperties(prefix = "edasm.topics")
public class EdasmTopicsProperties {

    private Map<String, String> names;

    public Map<String, String> getNames() {
        return names;
    }

    public void setNames(Map<String, String> names) {
        this.names = names;
    }

    public String getIngressEventsTopic() {
        return names.get("ingress-events");
    }

    public String getStateTransitionsTopic() {
        return names.get("state-transitions");
    }

    public String getActionCommandsTopic() {
        return names.get("action-commands");
    }

    public String getActionObservationsTopic() {
        return names.get("action-observations");
    }

    public String getDlqTopic() {
        return names.get("dlq");
    }
}
