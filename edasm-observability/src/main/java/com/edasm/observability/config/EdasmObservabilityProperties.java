package com.edasm.observability.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "edasm.observability")
public class EdasmObservabilityProperties {

    private boolean tracingEnabled = true;
    private boolean metricsEnabled = true;
    private boolean mdcFilterEnabled = true;
    private String otlpEndpoint = "http://localhost:4318";
    private String serviceVersion = "0.1.0";

    public boolean isTracingEnabled() { return tracingEnabled; }
    public void setTracingEnabled(boolean tracingEnabled) { this.tracingEnabled = tracingEnabled; }

    public boolean isMetricsEnabled() { return metricsEnabled; }
    public void setMetricsEnabled(boolean metricsEnabled) { this.metricsEnabled = metricsEnabled; }

    public boolean isMdcFilterEnabled() { return mdcFilterEnabled; }
    public void setMdcFilterEnabled(boolean mdcFilterEnabled) { this.mdcFilterEnabled = mdcFilterEnabled; }

    public String getOtlpEndpoint() { return otlpEndpoint; }
    public void setOtlpEndpoint(String otlpEndpoint) { this.otlpEndpoint = otlpEndpoint; }

    public String getServiceVersion() { return serviceVersion; }
    public void setServiceVersion(String serviceVersion) { this.serviceVersion = serviceVersion; }
}