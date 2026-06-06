# Event-Driven Agentic State Machine (EDASM) Architecture

## 1. Purpose and Scope

This document defines the target architecture for an Event-Driven Agentic State Machine (EDASM) for AI-driven development and runtime orchestration.

Primary goals:

- Maintain continuously updated agent context under strict token budgets.
- Preserve session continuity with ordered, partition-safe event processing.
- Separate hot operational state from long-term semantic memory.
- Execute deterministic state transitions under concurrency.
- Run middleware dependencies in Docker for reproducible environments.

---

## 2. Architecture Principles

1. Event-first orchestration
- Every meaningful state transition emits an event.
- Ingress is decoupled from processing via durable queues.

2. Session affinity and ordering
- Routing is keyed by `sessionId`.
- Per-session ordering is guaranteed by partition strategy.

3. Three-tier memory model
- Working memory: immediate prompt context.
- Episodic memory: chronological interaction ledger.
- Semantic memory: vectorized long-term retrieval.

4. Bounded context assembly
- Context is policy-built, never full-history appended.
- Relevance scoring, summarization, and eviction are mandatory controls.

5. Deterministic mutation
- Hot state uses optimistic concurrency and atomic updates.
- Idempotency keys prevent duplicate side effects.

6. Continuous reflection
- Reflection is event-driven and scheduled, not ad hoc.

---

## 3. Logical Layers

- Presentation Layer
  - Event ingress via HTTP/WebSocket/SSE.

- Routing and Messaging Layer
  - Session-sticky routing and partitioned event distribution.

- Application Layer
  - State Manager, Context Transformer, LLM Orchestrator, Action Execution.

- Storage Layer
  - Redis (hot state) and PostgreSQL + pgvector (episodic + semantic).

- Infrastructure Layer
  - Kafka, Temporal, observability stack, model provider adapters.

---

## 4. Recommended Java Stack

Runtime and framework:

- Java 21 (LTS)
- Spring Boot 3.3+
- Spring WebFlux
- Spring for Apache Kafka
- Spring Data Redis
- Spring Data JDBC or JPA

Workflow and async control:

- Temporal Java SDK

Data and memory:

- Redis 7 (hot state, short-lived context, atomic Lua updates)
- PostgreSQL 16 + pgvector (episodic journal + semantic retrieval)

Observability:

- Micrometer + Prometheus
- OpenTelemetry (OTLP exporter)
- Grafana + Loki (or ELK)

Testing:

- JUnit 5
- Testcontainers (Kafka, Redis, PostgreSQL, Temporal)
- ArchUnit for architecture boundary enforcement

---

## 5. Dockerized Middleware Dependencies

Mandatory middleware services (Docker):

- Kafka (KRaft)
- Redis
- PostgreSQL + pgvector
- Temporal server + Temporal UI
- OpenTelemetry Collector
- Prometheus + Grafana

Recommended optional tools:

- Kafka UI
- Schema Registry (if Avro/Protobuf contracts)
- Jaeger/Tempo for trace backend

Environment requirements:

- One-command startup with Docker Compose
- Health checks for every dependency
- Persistent volumes for Kafka/PostgreSQL

---

## 6. Core Components and Responsibilities

### 6.1 Event Receiver

Responsibilities:

- Receive external events/user inputs.
- Validate payload/auth metadata.
- Normalize to canonical internal envelope.
- Extract `sessionId`, `correlationId`, `traceId`.

Java implementation:

- Spring WebFlux endpoints and streaming channels.

### 6.2 Session-Sticky Router

Responsibilities:

- Compute partition key from `sessionId`.
- Preserve in-order processing for each session.

Java implementation:

- Kafka producer keyed by `sessionId`.

### 6.3 Distributed Queue

Responsibilities:

- Buffer work and absorb spikes.
- Enable retry, replay, and DLQ.
- Decouple ingress from worker throughput.

Topic set:

- `edasm.ingress.events`
- `edasm.state.transitions`
- `edasm.actions.commands`
- `edasm.actions.observations`
- `edasm.memory.summarization`
- `edasm.reflection.requests`
- `edasm.dlq`

### 6.4 State Manager

Responsibilities:

- Enforce valid state transitions.
- Apply optimistic concurrency (`expectedVersion == currentVersion`).
- Persist state checkpoints and emit transition events.

Storage usage:

- Redis for current session snapshot and hot flags.
- PostgreSQL for durable transition and audit timeline.

### 6.5 Context Transformer

Responsibilities:

- Assemble context from hot turns, episodic summaries, and semantic matches.
- Apply relevance scoring and token budget constraints.
- Trigger summarization when thresholds are exceeded.

### 6.6 LLM Reasoning Core

Responsibilities:

- Invoke model provider through abstraction layer.
- Stream token output.
- Produce structured, machine-consumable action intents.

### 6.7 Action Execution

Responsibilities:

- Execute tool calls and workflow steps.
- Handle retries/timeouts/compensation.
- Emit outcome events to queue.

Java implementation:

- Temporal workflows and activities.

### 6.8 Summarization and Reflection Workers

Responsibilities:

- Compress old context into high-signal episodic summaries.
- Evaluate goal progress and strategy fit.
- Emit re-planning hints when conditions change.

---

## 7. Memory Architecture

### Working Memory

Store: Redis

Content:

- Recent turns
- Active goals and current plan
- High-priority tool outcomes

Policy:

- Strict token budget envelope
- Relevance-based inclusion
- Sliding TTL with pinned critical keys

### Episodic Memory

Store: PostgreSQL

Content:

- Append-only action/observation timeline
- State transition history
- Summarization artifacts

### Semantic Memory

Store: PostgreSQL + pgvector

Content:

- Embeddings for summaries and selected key events

Retrieval:

- Similarity search + metadata filters (session, recency, confidence)

---

## 8. Relevance, Filtering, and Prompt Budget Policy

Incoming context relevance score $R$:

$$
R = 0.40 \cdot S_{semantic} + 0.30 \cdot S_{recency} + 0.20 \cdot S_{goal\_alignment} + 0.10 \cdot S_{tool\_criticality}
$$

Storage/inclusion policy:

- `R >= 8`: include in working memory
- `5 <= R < 8`: store in episodic, include on-demand
- `R < 5`: archive-only

Summarization triggers:

- Prompt budget usage above threshold (for example 70%)
- Event-count threshold exceeded
- Workflow milestone reached

Reflection triggers:

- Every M reasoning cycles
- Goal change from user or external signal
- Significant contradiction in new observations

---

## 9. State Model

Suggested session states:

- `RECEIVED`
- `ROUTED`
- `CONTEXT_BUILT`
- `REASONING`
- `ACTION_PENDING`
- `ACTION_COMPLETED`
- `REFLECTING`
- `SUMMARIZED`
- `FAILED`

Transition constraints:

- Idempotent handling by `eventId`
- Monotonic `stateVersion`
- Invalid transitions rejected and logged
- Poison events redirected to `edasm.dlq`

---

## 10. Canonical Event Envelope

Every event should include:

- `eventId`
- `eventType`
- `sessionId`
- `tenantId`
- `correlationId`
- `causationId`
- `occurredAt` (UTC)
- `schemaVersion`
- `payload`
- `metadata`

Contract controls:

- Registry-backed schema validation
- Backward-compatible evolution rules
- Versioned payload handlers

---

## 11. End-to-End Sequence

```mermaid
sequenceDiagram
    participant U as User/External Source
    participant ER as Event Receiver
    participant K as Kafka
    participant SM as State Manager
    participant R as Redis
    participant P as PostgreSQL+pgvector
    participant CT as Context Transformer
    participant L as LLM Core
    participant AX as Action Execution (Temporal)

    U->>ER: Input Event
    ER->>K: Publish (key=sessionId)
    K->>SM: Deliver partitioned event
    SM->>R: Atomic state update
    SM->>P: Append episodic record
    SM->>K: Publish observation/state transition
    K->>CT: Trigger context assembly
    CT->>R: Fetch hot context
    CT->>P: Fetch summaries + semantic hits
    CT->>L: Invoke model with bounded context
    L->>K: Emit action intent
    K->>AX: Execute action workflow
    AX->>K: Emit action outcome
    K->>SM: Apply resulting state transition
```

---

## 12. Security and Governance

- OAuth2/JWT for ingress authn/authz
- mTLS for internal service traffic (where required)
- PII redaction before semantic indexing
- Encryption in transit and at rest
- Immutable audit logs for transitions and tool actions

AI governance hooks:

- Prompt/response logging with redaction
- Tool execution policy checks
- Decision-trace metadata on high-impact actions

---

## 13. Reliability and Failure Handling

- At-least-once delivery with idempotent consumers
- Retry with exponential backoff
- Dead-letter topic with replay tooling
- Circuit breakers around LLM/tool providers
- Temporal compensation for multi-step action failures

Disaster recovery baseline:

- PostgreSQL backups and PITR
- Kafka topic retention/replication policy
- Redis persistence policy aligned to environment SLO

---

## 14. Observability

Tracing:

- End-to-end traces from ingress to action outcome
- Correlate with `traceId`, `sessionId`, `correlationId`

Metrics:

- Queue lag per topic/partition
- State transition latency and failure rate
- Context build latency and token utilization
- LLM latency, token count, timeout/error rate
- Summarization and reflection frequency

Logging:

- Structured JSON logs
- Mandatory keys: `sessionId`, `eventId`, `stateVersion`, `traceId`

---

## 15. Java Module Blueprint (Monorepo)

- `edasm-common` (event contracts, shared DTOs, policy models)
- `edasm-ingress-service` (HTTP/WebSocket ingress + publishing)
- `edasm-state-service` (state machine and OCC)
- `edasm-context-service` (retrieval/ranking/prompt assembly)
- `edasm-reasoning-service` (LLM abstraction and provider adapters)
- `edasm-action-service` (Temporal workflows and tool adapters)
- `edasm-memory-service` (summarization/reflection workers)
- `edasm-observability` (cross-service telemetry config)

Build recommendation:

- Maven multi-module with Java 21

---

## 16. Baseline Maven Dependencies

Core:

- `org.springframework.boot:spring-boot-starter-webflux`
- `org.springframework.boot:spring-boot-starter-actuator`
- `org.springframework.kafka:spring-kafka`
- `org.springframework.boot:spring-boot-starter-data-redis`
- `org.springframework.boot:spring-boot-starter-data-jdbc` (or JPA)
- `io.temporal:temporal-sdk`
- `io.micrometer:micrometer-registry-prometheus`
- `io.opentelemetry:opentelemetry-exporter-otlp`

Optional:

- `org.apache.avro:avro`
- `io.confluent:kafka-schema-registry-client`

---

## 17. AI-Driven Development Guardrails

Implementation order:

1. Define event schemas and state transition contracts first.
2. Build idempotent consumers and replay-safe handlers.
3. Implement context assembler with strict budget policy.
4. Add model adapter and structured output contracts.
5. Add summarization/reflection workers.
6. Add observability and failure drills.

Definition of done:

- End-to-end session ordering preserved
- Deterministic transitions under concurrent load
- Prompt budget reliably enforced
- Summarization/reflection active and measurable
- Full timeline reconstructable from queue + database

---

## 18. Adopted ADRs

- [ADR-001: Kafka vs Redis Streams as primary bus](wiki/decisions/ADR-001-kafka-vs-redis-streams-primary-bus.md)
- [ADR-002: Redis OCC via Lua vs DB-first locking](wiki/decisions/ADR-002-redis-occ-lua-vs-db-first-locking.md)
- [ADR-003: Prompt assembly and truncation precedence](wiki/decisions/ADR-003-prompt-assembly-and-truncation-precedence.md)
- [ADR-004: Temporal workflow boundaries and retry policy](wiki/decisions/ADR-004-temporal-workflow-boundaries-and-retry-policy.md)
- [ADR-005: Embedding model/provider strategy](wiki/decisions/ADR-005-embedding-model-and-provider-strategy.md)

---

## 19. Deployment Topology (Target)

- Stateless Java services on Kubernetes (preferred) or Docker Swarm
- Managed PostgreSQL and Redis in production where possible
- Kafka sizing by concurrent session volume and lag SLO
- Autoscaling driven by queue lag, CPU, latency, and error budget

This architecture provides a scalable and deterministic foundation for event-driven agent workflows while preserving context quality through memory layering, relevance filtering, summarization, and continuous reflection.

---

## 20. Operational Targets and Capacity Assumptions

Default SLO targets (to be tuned per environment):

- Ingress availability: 99.9% monthly
- P95 event-to-state-transition latency: <= 2.0 seconds
- P95 context assembly latency: <= 600 ms
- P95 model round-trip latency: <= 4.0 seconds
- Dead-letter ratio: < 0.1% of processed events

Capacity assumptions for initial production sizing:

- Concurrent active sessions: 5,000
- Peak ingress rate: 10,000 events/minute
- Initial Kafka partitions for ingress and transition topics: 48
- Sustained consumer lag budget per critical topic: < 30 seconds

Scaling policy:

- Scale consumers on lag, CPU, and processing latency SLO breach trends
- Scale context/LLM workers separately from state workers to isolate bottlenecks

---

## 21. Data Retention and Privacy Classification

Retention baseline:

- Working memory in Redis: short-lived TTL, default 24 hours unless session is active
- Episodic timeline in PostgreSQL: 90 days hot retention, then archive tier
- Semantic vectors: 180 days with periodic quality and relevance pruning
- Audit logs: minimum 365 days

Data classes:

- Class A: Sensitive user payloads and tool outputs
- Class B: Operational metadata (sessionId, correlationId, timings)
- Class C: Derived summaries and embeddings

Controls:

- Redact Class A before embedding/indexing
- Encrypt Class A and Class C at rest
- Enforce tenant-scoped retrieval filters for all semantic queries

---

## 22. Architecture Review Cadence

- Weekly architecture operations review: SLOs, lag, DLQ, and failure trends
- Monthly ADR compliance review: verify implementation aligns with accepted decisions
- Quarterly architecture recalibration: sizing, model/provider strategy, and retention policy tuning
