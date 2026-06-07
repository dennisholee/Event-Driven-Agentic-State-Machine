# EDASM Architecture Overview

**Event-Driven Agentic State Machine** — a production-grade AI orchestration platform for building stateful, event-driven, session-consistent AI agents.

---

## Table of Contents

1. [System Architecture](#1-system-architecture)
2. [Module Map](#2-module-map)
3. [Data Flow: End-to-End Event Loop](#3-data-flow-end-to-end-event-loop)
4. [Infrastructure & Deployment](#4-infrastructure--deployment)
5. [Kafka Topics Reference](#5-kafka-topics-reference)
6. [State Machine Model](#6-state-machine-model)
7. [Tri-Tier Memory Model](#7-tri-tier-memory-model)
8. [Observability Stack](#8-observability-stack)

---

## 1. System Architecture

```
┌─────────────────┐     ┌──────────────────────────────────────────────────────────────┐
│   External       │     │                     EDASM Platform                            │
│   Sources        │     │                                                               │
│                  │     │  ┌────────────┐    ┌────────────┐    ┌──────────────────┐     │
│  Web App ───────┼─────┼─▶│  INGRESS   │───▶│  KAFKA     │───▶│  STATE SERVICE   │     │
│                  │     │  │  :8080     │    │  :9092     │    │  :8081            │     │
│  Slack ─────────┼─────┼─▶│            │    │            │    │                   │     │
│                  │     │  └────────────┘    └────────────┘    └───────┬───────────┘     │
│  Webhook ───────┼─────┼─▶                                            │                  │
│                  │     │                    ┌────────────┐            │                  │
│                  │     │                    │  CONTEXT   │◀───────────┘                  │
│                  │     │                    │  :8082     │                               │
│                  │     │                    └──────┬─────┘                               │
│                  │     │                           │                                    │
│                  │     │                    ┌──────▼──────┐                             │
│                  │     │                    │  REASONING  │                             │
│                  │     │                    │  :8084      │                             │
│                  │     │                    └──────┬──────┘                             │
│                  │     │                           │                                    │
│                  │     │                    ┌──────▼──────┐                             │
│                  │     │                    │   ACTION    │                             │
│                  │     │                    │  (Temporal) │                             │
│                  │     │                    │  :7233      │                             │
│                  │     │                    └─────────────┘                             │
│                  │     │                                                               │
│                  │     │  ┌──────────────────────────────────────────────────────┐     │
│                  │     │  │              MEMORY SERVICE (:8085)                  │     │
│                  │     │  │  ┌──────────┐    ┌──────────┐    ┌─────────────┐   │     │
│                  │     │  │  │ WORKING  │    │ EPISODIC │    │  SEMANTIC   │   │     │
│                  │     │  │  │ (Redis)  │    │ (Postgres)│   │  (pgvector) │   │     │
│                  │     │  │  └──────────┘    └──────────┘    └─────────────┘   │     │
│                  │     │  └──────────────────────────────────────────────────────┘     │
│                  │     │                                                               │
│                  │     │  ┌────────────────────────────┐                              │
│                  │     │  │  OBSERVABILITY LIBRARY     │                              │
│                  │     │  │  (Tracing / Metrics / MDC) │                              │
│                  │     │  └────────────────────────────┘                              │
│                  │     └──────────────────────────────────────────────────────────────┘
└─────────────────┘
```

### Core Architecture Principles

| Principle | Implementation |
|-----------|---------------|
| **Event-first orchestration** | Every meaningful state transition emits an event. Ingress decoupled from processing via Kafka |
| **Session affinity & ordering** | Routing keyed by `sessionId`; per-session ordering guaranteed by Kafka partition strategy |
| **Three-tier memory** | Working (Redis hot state), Episodic (PostgreSQL timeline), Semantic (pgvector retrieval) |
| **Bounded context assembly** | Context is policy-built with relevance scoring, token budget, and truncation precedence |
| **Deterministic mutation** | Optimistic concurrency via version checks; idempotency keys prevent duplicate side effects |
| **Durable action execution** | Temporal workflows with retries, timeouts, and compensation paths |

---

## 2. Module Map

### Module Inventory

| Module | Port | Base Package | Purpose |
|--------|------|-------------|---------|
| `edasm-ingress-service` | 8080 | `com.edasm.ingress` | HTTP/SDK event ingestion, adapter pattern, Kafka publishing |
| `edasm-state-service` | 8081 | `com.edasm.state` | Deterministic state machine, OCC, DLQ replay |
| `edasm-context-service` | 8082 | `com.edasm.context` | Context assembly, relevance scoring, token budget enforcement |
| `edasm-reasoning-service` | 8084 | `com.edasm.reasoning` | LLM provider abstraction, fallback, action intent emission |
| `edasm-action-service` | 8083 | `com.edasm.action` | Temporal durable action execution |
| `edasm-memory-service` | 8085 | `com.edasm.memory` | Tri-tier memory (working/Redis, episodic/JDBC, semantic/pgvector) |
| `edasm-common` | — | `com.edasm.common` | Shared contracts, exceptions, policy models |
| `edasm-observability` | — | `com.edasm.observability` | Auto-configuration for tracing, metrics, MDC logging |

### Code Map: Key Classes

```
edasm-ingress-service/
└── src/main/java/com/edasm/ingress/
    ├── EdasmIngressApplication.java        # Spring Boot entry point
    ├── api/
    │   ├── IngestController.java           # POST /v1/events — main ingest endpoint
    │   ├── AdapterIngestController.java    # POST /v1/adapters/{type} — adapter-specific endpoints
    │   └── GlobalErrorHandler.java         # @RestControllerAdvice for error handling
    ├── adapter/
    │   ├── EventAdapter.java               # Interface for external source adapters
    │   ├── WebhookEventAdapter.java        # Generic webhook adapter
    │   ├── SlackEventAdapter.java          # Slack-specific adapter
    │   └── AdapterRegistry.java            # Registry + dynamic dispatch
    ├── model/
    │   ├── IngestRequest.java              # Request DTO (eventType, sessionId, tenantId, payload, metadata)
    │   └── IngestResponse.java             # Response DTO (eventId, sessionId, topic, status)
    ├── service/
    │   └── EventPublisherService.java      # Normalizes to CanonicalEventEnvelope, publishes to Kafka
    └── config/
        ├── AppConfig.java                  # Beans: ObjectMapper, Clock
        ├── EdasmTopicsProperties.java      # @ConfigurationProperties(prefix="edasm.topics")
        └── KafkaTopicConfig.java           # Topic provisioning (NewTopic beans)

edasm-state-service/
└── src/main/java/com/edasm/state/
    ├── service/
    │   ├── StateMachineService.java        # Core state machine with OCC
    │   └── DlqReplayService.java           # DLQ consumer + replay mechanism
    └── config/
        ├── KafkaConsumerConfig.java        # Kafka consumer wiring
        └── KafkaProducerConfig.java        # Kafka producer wiring

edasm-context-service/
└── src/main/java/com/edasm/context/
    ├── service/
    │   └── ContextAssemblyService.java     # Context assembly, scoring, token budget
    └── config/
        └── ContextConfig.java              # Scoring weights, budget thresholds

edasm-reasoning-service/
└── src/main/java/com/edasm/reasoning/
    ├── adapter/
    │   ├── LLMProviderAdapter.java         # Interface for LLM providers
    │   ├── WebhookLLMProviderAdapter.java  # HTTP webhook-based LLM
    │   └── SimulatedLLMProviderAdapter.java # Deterministic simulated LLM (default)
    ├── model/
    │   ├── LLMRequest.java                 # Request to LLM (messages, context, sessionId)
    │   ├── LLMResponse.java                # Response from LLM (content, tokenUsage, metadata)
    │   └── ActionIntent.java               # Structured intent: actionType, params, confidence, reasoning
    ├── service/
    │   ├── ReasoningOrchestratorService.java  # Orchestrates reasoning loop
    │   └── ContextEventListener.java          # Kafka consumer for context events
    └── config/
        ├── KafkaConsumerConfig.java
        ├── EdasmTopicsProperties.java
        └── ReasoningConfig.java            # Provider selection, token budget, fallback policy

edasm-action-service/
└── src/main/java/com/edasm/action/
    ├── workflow/
    │   ├── ActionExecutionWorkflow.java    # Temporal Workflow interface
    │   ├── ActionExecutionWorkflowImpl.java # Workflow implementation
    │   ├── ActionActivities.java           # Temporal Activity interface
    │   └── ActionActivitiesImpl.java       # Activity implementation
    ├── model/
    │   ├── ActionCommand.java              # Command to execute (actionType, params, idempotencyKey)
    │   └── ActionResult.java               # Result (success/failure, output, errorMessage)
    ├── service/
    │   ├── ActionExecutionService.java     # Wraps Temporal start/query/cancel
    │   └── ActionCommandListener.java      # Kafka consumer for action commands
    └── config/
        ├── TemporalConfig.java             # Temporal client + worker setup
        ├── EdasmTopicsProperties.java
        ├── KafkaConsumerConfig.java
        └── KafkaProducerConfig.java

edasm-memory-service/
└── src/main/java/com/edasm/memory/
    ├── api/
    │   └── MemoryRestController.java       # REST API for all three memory tiers
    ├── model/
    │   └── ...                             # Memory-specific DTOs
    ├── service/
    │   ├── WorkingMemoryService.java       # Abstract base
    │   ├── RedisWorkingMemoryService.java  # Redis implementation
    │   ├── EpisodicMemoryService.java      # Abstract base
    │   ├── JdbcEpisodicMemoryService.java  # PostgreSQL implementation
    │   ├── SemanticMemoryService.java      # Abstract base
    │   ├── JdbcSemanticMemoryService.java  # pgvector implementation
    │   └── SummarizationService.java       # Kafka consumer for summarization triggers
    └── config/
        ├── MemoryConfig.java               # Bean creation for memory services by profile
        ├── MemoryTopicsProperties.java
        ├── KafkaProducerConfig.java
        └── KafkaConsumerConfig.java

edasm-common/
└── src/main/java/com/edasm/common/
    ├── model/
    │   └── CanonicalEventEnvelope.java     # Universal event envelope
    ├── exception/
    │   └── ...                             # Shared exception classes
    └── policy/
        └── ...                             # Policy model classes

edasm-observability/
└── src/main/java/com/edasm/observability/
    ├── config/
    │   ├── EdasmObservabilityProperties.java
    │   ├── TracingConfig.java              # OpenTelemetry OTLP exporter setup
    │   ├── MetricsConfig.java              # Micrometer + Prometheus config
    │   └── ObservabilityAutoConfiguration.java  # Auto-config for dependency injection
    └── filter/
        └── MdcLoggingFilter.java           # WebFilter populating MDC with traceId/sessionId/correlationId
```

---

## 3. Data Flow: End-to-End Event Loop

### Sequence Diagram

```mermaid
sequenceDiagram
    participant Client as External Client
    participant IG as Ingress (:8080)
    participant K as Kafka
    participant ST as State (:8081)
    participant CX as Context (:8082)
    participant RE as Reasoning (:8084)
    participant AX as Action (Temporal)
    participant ME as Memory (:8085)
    participant OB as Observability

    Client->>IG: POST /v1/events
    Note over IG: Normalise to CanonicalEventEnvelope
    IG->>OB: MDC: traceId, sessionId
    IG->>K: Publish to edasm.ingress.events (key=sessionId)
    IG-->>Client: 202 Accepted {eventId, sessionId, topic}

    K->>ST: Deliver event (partition by sessionId)
    ST->>ME: Read current state from Redis (OCC)
    ST->>ST: Validate & apply state transition
    ST->>ME: Write state snapshot (Lua with version check)
    ST->>ME: Append episodic record (PostgreSQL)
    ST->>K: Publish observation/transition to edasm.state.transitions

    K->>CX: Deliver state transition event
    CX->>ME: Fetch working memory (Redis)
    CX->>ME: Fetch episodic summaries (PostgreSQL)
    CX->>ME: Query semantic memory (pgvector)
    CX->>CX: Compute relevance scores, enforce token budget
    CX->>K: Publish assembled context to edasm.context.events

    K->>RE: Deliver context event
    RE->>RE: Build LLM prompt (bounded context)
    RE->>RE: Invoke LLM provider (simulated or webhook)
    RE->>RE: Parse structured action intent
    RE->>K: Publish action intent to edasm.actions.commands

    K->>AX: Deliver action command
    AX->>AX: Start Temporal workflow
    AX->>AX: Execute activity (with retry)
    AX->>K: Publish action observation to edasm.actions.observations

    K->>ST: Deliver observation (loop back to state)
    ST->>ST: Apply resulting state transition
    ST->>ME: Update memory

    Note over IG,ME: Full event loop complete
```

### Canonical Event Envelope

Every event flowing through the system uses this envelope:

```java
public class CanonicalEventEnvelope {
    private String eventId;          // UUID, unique per event
    private String eventType;        // Semantic type (e.g. "user.message.received")
    private String sessionId;        // Session key for partitioning
    private String tenantId;         // Multi-tenant isolation
    private String correlationId;    // End-to-end correlation
    private String causationId;      // Parent event that caused this
    private Instant occurredAt;      // UTC timestamp
    private int schemaVersion;       // Payload schema version
    private Map<String, Object> payload;     // Domain-specific data
    private Map<String, String> metadata;    // Operational metadata
}
```

---

## 4. Infrastructure & Deployment

### Docker Compose Topology

| Service | Image | Port | Purpose |
|---------|-------|------|---------|
| Kafka | `confluentinc/cp-kafka:7.6.0` | 9092 | Event bus |
| Redis | `redis:7-alpine` | 6379 | Working memory |
| PostgreSQL | `pgvector/pgvector:0.7.0-pg16` | 5432 | Episodic + semantic memory |
| Temporal | `temporalio/auto-setup:1.26.2` | 7233 | Durable workflow engine |
| Temporal UI | `temporalio/ui:latest` | 8088 | Workflow visibility |

### Startup Sequence

```
docker compose up -d
```

Health check ordering is enforced:
1. PostgreSQL becomes healthy first (required by Temporal)
2. Temporal starts after PostgreSQL is healthy
3. All services wait for Kafka broker availability via `KAFKA_CFG_AUTO_CREATE_TOPICS_ENABLE=true`

### Build & Deploy

```bash
# Build all modules
mvn clean install -DskipTests

# Run individual services (each in its own terminal)
mvn spring-boot:run -pl edasm-ingress-service
mvn spring-boot:run -pl edasm-state-service -Dspring-boot.run.profiles=docker
mvn spring-boot:run -pl edasm-context-service
mvn spring-boot:run -pl edasm-reasoning-service
mvn spring-boot:run -pl edasm-action-service
mvn spring-boot:run -pl edasm-memory-service -Dspring-boot.run.profiles=docker
```

### Configuration Properties Reference

#### Global (pom.xml parent)

| Property | Default | Description |
|----------|---------|-------------|
| `java.version` | `21` | Java LTS version |
| `spring-boot.version` | `3.3.4` | Spring Boot version |
| `temporal-sdk.version` | `1.25.0` | Temporal Java SDK |

#### edasm-ingress-service (application.yml)

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8080` | HTTP listener port |
| `edasm.topics.ingress-events` | `edasm.ingress.events` | Kafka topic for ingested events |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker |

#### edasm-state-service (application.yml)

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8081` | HTTP listener port |
| `edasm.topics.state-transitions` | `edasm.state.transitions` | State transition events |

#### edasm-memory-service (application.yml + application-docker.yml)

| Property | Default | Profile | Description |
|----------|---------|---------|-------------|
| `edasm.memory.working.backend` | `redis` | docker | Working memory backend |
| `edasm.memory.working.default-ttl-seconds` | `3600` | docker | Redis key TTL |
| `edasm.memory.episodic.backend` | `postgres` | docker | Episodic backend |
| `edasm.memory.episodic.max-results` | `100` | docker | Max episodic query results |
| `edasm.memory.semantic.backend` | `postgres` | docker | Semantic backend |
| `edasm.memory.semantic.default-topk` | `10` | docker | Default top-K for vector search |
| `spring.profiles.active` | (none) | — | Activate `docker` for Redis+Postgres |

#### edasm-reasoning-service (application.yml)

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8084` | HTTP listener port |
| `edasm.reasoning.provider.simulated.enabled` | `true` | Use simulated LLM (no external dep) |
| `edasm.reasoning.provider.webhook.url` | (none) | URL for real LLM provider |
| `edasm.reasoning.token-budget` | `4096` | Max prompt tokens |
| `edasm.reasoning.fallback-strategy` | `failover` | Fallback on provider failure |

#### edasm-action-service (application.yml)

| Property | Default | Description |
|----------|---------|-------------|
| `edasm.temporal.target` | `localhost:7233` | Temporal server address |
| `edasm.temporal.namespace` | `default` | Temporal namespace |
| `edasm.temporal.task-queue` | `edasm-action-queue` | Task queue name |

#### edasm-observability (observability-auto-config)

| Property | Default | Description |
|----------|---------|-------------|
| `edasm.observability.tracing.enabled` | `true` | Enable OpenTelemetry tracing |
| `edasm.observability.tracing.endpoint` | `http://localhost:4318` | OTLP HTTP exporter |
| `edasm.observability.metrics.enabled` | `true` | Enable Micrometer metrics |
| `edasm.observability.metrics.prefix` | `edasm` | Metrics prefix |

---

## 5. Kafka Topics Reference

| Topic | Producer | Consumer | Purpose | Partition Key |
|-------|----------|----------|---------|---------------|
| `edasm.ingress.events` | Ingress Service | State Service | Raw ingested events | `sessionId` |
| `edasm.state.transitions` | State Service | Context Service | State change events | `sessionId` |
| `edasm.context.events` | Context Service | Reasoning Service | Assembled context | `sessionId` |
| `edasm.actions.commands` | Reasoning Service | Action Service | Action intents to execute | `sessionId` |
| `edasm.actions.observations` | Action Service | State Service | Action outcomes | `sessionId` |
| `edasm.memory.summarization` | Memory Service | Memory Service | Summarization trigger events | `sessionId` |
| `edasm.dlq` | Any service | State Service (DlqReplayService) | Poison/dead-letter events | `sessionId` |

---

## 6. State Machine Model

### States

| State | Description |
|-------|-------------|
| `RECEIVED` | Event accepted and validated |
| `ROUTED` | Event assigned to session partition |
| `CONTEXT_BUILT` | Context assembled with relevance scoring |
| `REASONING` | LLM provider invoked |
| `ACTION_PENDING` | Action intent emitted, awaiting execution |
| `ACTION_COMPLETED` | Action executed successfully |
| `REFLECTING` | Post-action reflection triggered |
| `SUMMARIZED` | Episodic summary generated |
| `FAILED` | Terminal error state |

### Transition Constraints

- Monotonic `stateVersion` — each transition must reference the current version
- Optimistic concurrency control: `expectedVersion == currentVersion` check via Redis Lua script
- Invalid transitions are rejected and logged
- Poison events are redirected to `edasm.dlq`

### Concurrency Model

```lua
-- Redis Lua script for atomic state update
local current = redis.call('HGET', KEYS[1], 'stateVersion')
if current ~= ARGV[1] then
    return redis.error_reply('Version conflict: expected ' .. ARGV[1] .. ' got ' .. current)
end
redis.call('HMSET', KEYS[1], unpack(ARGV[2]))
redis.call('EXPIRE', KEYS[1], ARGV[3])
return redis.status_reply('OK')
```

---

## 7. Tri-Tier Memory Model

### Tier Comparison

| Tier | Store | Content | TTL/Retention | Query Pattern |
|------|-------|---------|---------------|---------------|
| **Working** | Redis | Recent turns, active goals, current plan | Sliding TTL (default 1h), pinned keys bypass TTL | Key lookup by sessionId |
| **Episodic** | PostgreSQL | Append-only interaction timeline, state transitions | 90 days hot retention | SQL by sessionId, ordered by timestamp |
| **Semantic** | PostgreSQL + pgvector | Embeddings for summaries and key events | 180 days with pruning | Cosine similarity + metadata filters |

### Relevance Scoring

Incoming context relevance score R:

```
R = 0.40 * S_semantic + 0.30 * S_recency + 0.20 * S_goal_alignment + 0.10 * S_tool_criticality
```

**Storage Policy:**
- `R >= 8`: include in working memory
- `5 <= R < 8`: store in episodic, include on-demand
- `R < 5`: archive-only

**Summarization Triggers:**
- Prompt budget > 70% utilization
- Event count threshold exceeded
- Workflow milestone reached

---

## 8. Observability Stack

### Tracing

- **Provider:** OpenTelemetry with OTLP exporter
- **Correlation:** End-to-end traces correlated via `traceId`, `sessionId`, `correlationId`
- **MdcLoggingFilter:** Injects traceId, sessionId, correlationId into reactive context MDC on every HTTP request

### Metrics

All metrics published via Micrometer with `edasm` prefix:

| Metric Category | Key Metrics |
|----------------|-------------|
| Queue | Lag per topic/partition |
| State | Transition latency, failure rate, version conflict rate |
| Context | Assembly latency, token utilization |
| LLM | Invocation latency, token count, timeout/error rate |
| Memory | Episodic/semantic query latency, cache hit rate |
| Action | Execution latency, retry count, compensation rate |

### Logging

- Structured JSON logs via Logback
- Mandatory MDC keys: `sessionId`, `eventId`, `stateVersion`, `traceId`
- MdcLoggingFilter extracts `X-Trace-Id`, `X-Session-Id`, `X-Correlation-Id` from request headers

### Default SLO Targets

| Metric | Target |
|--------|--------|
| Ingress availability | 99.9% monthly |
| P95 event-to-state-transition | ≤ 2.0 seconds |
| P95 context assembly | ≤ 600 ms |
| P95 model round-trip | ≤ 4.0 seconds |
| Dead-letter ratio | < 0.1% of processed events |