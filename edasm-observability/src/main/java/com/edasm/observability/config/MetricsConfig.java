package com.edasm.observability.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@ConditionalOnProperty(value = "edasm.observability.metrics-enabled", havingValue = "true", matchIfMissing = true)
public class MetricsConfig {

    private static final Logger log = LoggerFactory.getLogger(MetricsConfig.class);

    @Bean
    public Counter eventIngestedCounter(MeterRegistry registry) {
        return Counter.builder("edasm.events.ingested")
                .description("Total events ingested by service")
                .register(registry);
    }

    @Bean
    public Counter eventProcessedCounter(MeterRegistry registry) {
        return Counter.builder("edasm.events.processed")
                .description("Total events processed successfully")
                .register(registry);
    }

    @Bean
    public Counter eventFailedCounter(MeterRegistry registry) {
        return Counter.builder("edasm.events.failed")
                .description("Total events that failed processing")
                .register(registry);
    }

    @Bean
    public Counter llmRequestsCounter(MeterRegistry registry) {
        return Counter.builder("edasm.llm.requests")
                .description("Total LLM inference requests")
                .register(registry);
    }

    @Bean
    public Counter llmErrorsCounter(MeterRegistry registry) {
        return Counter.builder("edasm.llm.errors")
                .description("Total LLM inference errors")
                .register(registry);
    }

    @Bean
    public Timer stateTransitionTimer(MeterRegistry registry) {
        return Timer.builder("edasm.state.transition.duration")
                .description("Duration of state transitions")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }

    @Bean
    public Timer llmRequestTimer(MeterRegistry registry) {
        return Timer.builder("edasm.llm.request.duration")
                .description("Duration of LLM inference requests")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }

    @Bean
    public Timer contextAssemblyTimer(MeterRegistry registry) {
        return Timer.builder("edasm.context.assembly.duration")
                .description("Duration of context assembly")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }
}