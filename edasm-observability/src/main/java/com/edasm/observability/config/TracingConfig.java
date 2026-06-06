package com.edasm.observability.config;

import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(value = "edasm.observability.tracing-enabled", havingValue = "true", matchIfMissing = true)
public class TracingConfig {

    private static final Logger log = LoggerFactory.getLogger(TracingConfig.class);

    @Value("${spring.application.name:edasm}")
    private String serviceName;

    @Value("${edasm.observability.otlp-endpoint:http://localhost:4318}")
    private String otlpEndpoint;

    @Bean
    @ConditionalOnProperty(value = "edasm.observability.otlp-exporter-enabled", havingValue = "true", matchIfMissing = false)
    public OtlpHttpSpanExporter otlpHttpSpanExporter() {
        log.info("Configuring OTLP HTTP span exporter to endpoint: {}", otlpEndpoint);
        return OtlpHttpSpanExporter.builder()
                .setEndpoint(otlpEndpoint + "/v1/traces")
                .build();
    }
}