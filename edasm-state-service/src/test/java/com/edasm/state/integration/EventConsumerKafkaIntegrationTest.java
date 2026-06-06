package com.edasm.state.integration;

import com.edasm.common.model.CanonicalEventEnvelope;
import com.edasm.state.config.EdasmTopicsProperties;
import com.edasm.state.service.EventConsumerService;
import com.edasm.state.service.StateMachineService;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for EventConsumerService consuming from Kafka.
 * Per FR-006 to FR-008: deterministic state transitions, version checks, event emission.
 */
@Testcontainers
@Tag("integration")
class EventConsumerKafkaIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(EventConsumerKafkaIntegrationTest.class);

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.6.0"))
            .withEmbeddedZookeeper();

    private StateMachineService stateMachineService;

    @BeforeEach
    void setUp() throws Exception {
        String bootstrapServers = kafka.getBootstrapServers();

        // Create the ingress-events topic via AdminClient
        Properties adminProps = new Properties();
        adminProps.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        try (AdminClient admin = AdminClient.create(adminProps)) {
            admin.createTopics(List.of(new NewTopic("edasm.ingress.events", 1, (short) 1)))
                    .all().get(10, TimeUnit.SECONDS);
        }

        // Set up real service instances with mock KafkaTemplate
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> mockKafkaTemplate = org.mockito.Mockito.mock(KafkaTemplate.class);
        EdasmTopicsProperties topicsProps = new EdasmTopicsProperties();
        java.util.Map<String, String> names = new java.util.HashMap<>();
        names.put("state-transitions", "edasm.state.transitions");
        topicsProps.setNames(names);
        stateMachineService = new StateMachineService(mockKafkaTemplate, topicsProps);
        EventConsumerService consumerService = new EventConsumerService(stateMachineService);

        // Configure listener container manually with Testcontainers bootstrap servers
        ContainerProperties containerProps = new ContainerProperties("edasm.ingress.events");
        containerProps.setMessageListener(
                (org.springframework.kafka.listener.MessageListener<String, CanonicalEventEnvelope>)
                        record -> consumerService.consumeEvent(record.value()));

        Map<String, Object> consumerConfig = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class,
                ConsumerConfig.GROUP_ID_CONFIG, "edasm-state-service-test",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                JsonDeserializer.TRUSTED_PACKAGES, "com.edasm.common.model",
                JsonDeserializer.VALUE_DEFAULT_TYPE, CanonicalEventEnvelope.class.getName()
        );

        DefaultKafkaConsumerFactory<String, CanonicalEventEnvelope> consumerFactory =
                new DefaultKafkaConsumerFactory<>(consumerConfig);

        ConcurrentMessageListenerContainer<String, CanonicalEventEnvelope> container =
                new ConcurrentMessageListenerContainer<>(consumerFactory, containerProps);
        container.setConcurrency(1);
        container.start();
    }

    @Test
    void shouldProcessEventFromKafkaAndTransitionState() throws Exception {
        CanonicalEventEnvelope event = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("user.message.received")
                .sessionId("session-123")
                .tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now())
                .schemaVersion("1.0")
                .build();

        produceEvent(event);

        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    var state = stateMachineService.getState("session-123");
                    assertNotNull(state, "State should exist after consuming event");
                    assertEquals("RECEIVED", state.getCurrentState());
                    assertEquals(1L, state.getStateVersion());
                });
    }

    @Test
    void shouldProcessMultipleEventsInOrder() throws Exception {
        String sessionId = "session-456";

        CanonicalEventEnvelope event1 = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("user.message.received")
                .sessionId(sessionId).tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now()).schemaVersion("1.0").build();

        CanonicalEventEnvelope event2 = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("event.routed")
                .sessionId(sessionId).tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now()).schemaVersion("1.0").build();

        produceEvent(event1);
        produceEvent(event2);

        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    var state = stateMachineService.getState(sessionId);
                    assertNotNull(state);
                    assertEquals("ROUTED", state.getCurrentState());
                    assertEquals(2L, state.getStateVersion());
                });
    }

    @Test
    void shouldHandleConcurrentSessions() throws Exception {
        CanonicalEventEnvelope event1 = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("user.message.received")
                .sessionId("session-concurrent-a").tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now()).schemaVersion("1.0").build();

        CanonicalEventEnvelope event2 = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("user.message.received")
                .sessionId("session-concurrent-b").tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now()).schemaVersion("1.0").build();

        produceEvent(event1);
        produceEvent(event2);

        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    assertNotNull(stateMachineService.getState("session-concurrent-a"));
                    assertNotNull(stateMachineService.getState("session-concurrent-b"));
                    assertEquals("RECEIVED",
                            stateMachineService.getState("session-concurrent-a").getCurrentState());
                    assertEquals("RECEIVED",
                            stateMachineService.getState("session-concurrent-b").getCurrentState());
                });
    }

    @Test
    void shouldRejectInvalidTransitionViaKafka() throws Exception {
        // Send an event type that maps to an unreachable state from null
        CanonicalEventEnvelope event = CanonicalEventEnvelope.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("action.completed") // Only reachable after ACTION_PENDING
                .sessionId("session-invalid").tenantId("tenant-a")
                .correlationId(UUID.randomUUID().toString())
                .occurredAt(Instant.now()).schemaVersion("1.0").build();

        produceEvent(event);

        // Wait a bit — the exception is caught by EventConsumerService, so state remains null
        Thread.sleep(2000);
        assertNull(stateMachineService.getState("session-invalid"));
    }

    // --- Helpers ---

    private void produceEvent(CanonicalEventEnvelope event) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class.getName());

        try (KafkaProducer<String, CanonicalEventEnvelope> producer = new KafkaProducer<>(props)) {
            producer.send(new ProducerRecord<>("edasm.ingress.events", event.getSessionId(), event));
            producer.flush();
        }
    }
}