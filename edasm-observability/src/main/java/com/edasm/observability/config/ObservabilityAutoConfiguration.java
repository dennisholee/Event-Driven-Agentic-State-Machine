package com.edasm.observability.config;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.config.MeterFilterReply;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@EnableConfigurationProperties(EdasmObservabilityProperties.class)
@Import({TracingConfig.class, MetricsConfig.class})
public class ObservabilityAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(ObservabilityAutoConfiguration.class);

    private final EdasmObservabilityProperties properties;

    public ObservabilityAutoConfiguration(EdasmObservabilityProperties properties) {
        this.properties = properties;
        log.info("EDASM Observability auto-configuration loaded: tracing={}, metrics={}, mdc={}",
                properties.isTracingEnabled(), properties.isMetricsEnabled(), properties.isMdcFilterEnabled());
    }

    @Bean
    @ConditionalOnProperty(value = "edasm.observability.metrics-enabled", havingValue = "true", matchIfMissing = true)
    public MeterRegistryCustomizer<MeterRegistry> metricsCommonTags() {
        return registry -> registry.config()
                .commonTags("application", "${spring.application.name:edasm}")
                .commonTags("version", properties.getServiceVersion());
    }

    @Bean
    @ConditionalOnProperty(value = "edasm.observability.metrics-enabled", havingValue = "true", matchIfMissing = true)
    public MeterFilter excludeHighCardinalityMetrics() {
        return new MeterFilter() {
            @Override
            public MeterFilterReply accept(Meter.Id id) {
                String name = id.getName();
                if (name.startsWith("jvm.") || name.startsWith("process.") || name.startsWith("system.")) {
                    return MeterFilterReply.NEUTRAL;
                }
                if (name.contains("max") && name.contains("memory")) {
                    return MeterFilterReply.NEUTRAL;
                }
                return MeterFilterReply.NEUTRAL;
            }

            @Override
            public DistributionStatisticConfig configure(Meter.Id id, DistributionStatisticConfig config) {
                if (id.getName().startsWith("edasm.")) {
                    return DistributionStatisticConfig.builder()
                            .percentilesHistogram(true)
                            .percentiles(0.5, 0.95, 0.99)
                            .build()
                            .merge(config);
                }
                return config;
            }
        };
    }
}