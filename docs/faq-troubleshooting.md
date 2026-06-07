# EDASM FAQ & Troubleshooting Guide

**Answers to Common Questions and Solutions to Known Issues**

---

## Table of Contents

1. [General FAQ](#1-general-faq)
2. [Getting Started Issues](#2-getting-started-issues)
3. [Runtime Troubleshooting](#3-runtime-troubleshooting)
4. [Kafka & Messaging](#4-kafka--messaging)
5. [Memory Service](#5-memory-service)
6. [State Machine & Concurrency](#6-state-machine--concurrency)
7. [Reasoning & LLM](#7-reasoning--llm)
8. [Action Execution & Temporal](#8-action-execution--temporal)
9. [Observability & Monitoring](#9-observability--monitoring)
10. [Performance & Scaling](#10-performance--scaling)
11. [Common Error Codes](#11-common-error-codes)

---

## 1. General FAQ

### Q1: What is EDASM and what problem does it solve?

EDASM (Event-Driven Agentic State Machine) is a production-grade AI orchestration platform. It solves the core problems teams face when moving AI agents from prototypes to production:

- **Lost context** across long or delayed interactions → Tri-tier memory with relevance filtering
- **Unsafe multi-step actions** → Durable Temporal workflows with retries and compensation
- **Non-deterministic state** under concurrency → Optimistic concurrency control with version checks
- **Poor observability** → End-to-end tracing, MDC logging, and Prometheus metrics built-in

### Q2: What are the system requirements?

| Requirement | Minimum | Recommended |
|-------------|---------|-------------|
| Java | 21 | 21+ |
| Maven | 3.9 | 3.9+ |
| Docker | 24.0 | 25.0+ |
| Docker Compose | 2.20 | 2.27+ |
| RAM (for all services) | 8GB | 16GB |
| Disk | 10GB | 50GB (with Docker images) |

### Q3: Can I run individual services without Docker?

Yes, but you need to provide the middleware dependencies (Kafka, Redis, PostgreSQL, Temporal) yourself. The Docker Compose file provides all of them with a single command. Each service can be started independently with:

```bash
mvn spring-boot:run -pl edasm-ingress-service
```

However, the memory service requires either Redis/PostgreSQL running or the default in-memory mock (which has no persistence).

### Q4: What LLM providers are supported?

Currently two modes:
- **Simulated** (default) — Returns deterministic responses, no external dependency. Ideal for development and CI.
- **Webhook** — Sends requests to any HTTP endpoint (OpenAI, Anthropic, Azure OpenAI, etc.)

The `LLMProviderAdapter` interface allows adding new providers. See `WebhookLLMProviderAdapter.java` as a reference implementation.

### Q5: How do I switch from simulated to a real LLM?

Set the following in `application.yml`:

```yaml
edasm:
  reasoning:
    provider:
      simulated:
        enabled: false
      webhook:
        url: https://api.openai.com/v1/chat/completions
```

You may also need to set authentication headers or API keys in the webhook adapter configuration.

### Q6: Is this production-ready?

EDASM Phase 1 implements the MVP foundation. The architecture is designed for production, but you should review:

- **Security**: JWT/OAuth2 integration for ingress (not yet implemented)
- **Scaling**: Kafka partition sizing and consumer group configuration
- **Persistence**: PostgreSQL backup strategy and Redis persistence policy
- **Monitoring**: Grafana dashboards and alert rules (Prometheus metrics are exposed)

### Q7: How do I contribute or report issues?

This is an open-source project. Contributions are welcome via pull requests. For issues, please open a GitHub issue with:

- EDASM version (commit hash)
- Service logs (with timestamps)
- Steps to reproduce
- Expected vs actual behavior

---

## 2. Getting Started Issues

### Issue: `docker compose up -d` fails

**Symptoms:**
```
Error response from daemon: ... port is already allocated
Container exited with code 137
```

**Solutions:**

1. **Port conflicts**: Ensure ports 5432, 6379, 9092, 7233, 8088 are free:
   ```bash
   lsof -i :5432 -i :6379 -i :9092 -i :7233 -i :8088
   ```

2. **Docker not running**: Start Docker Desktop and wait for it to show "Running".

3. **Resource limits**: Increase Docker memory allocation (minimum 4GB for middleware):
   - Docker Desktop → Settings → Resources → Memory → Set to 8GB+

4. **Kafka fails to start**: Kafka sometimes needs a retry. Run:
   ```bash
   docker compose down
   docker compose up -d
   ```

### Issue: `mvn clean install` fails

**Symptoms:**
```
[ERROR] Failed to execute goal ... (compilation failure)
[ERROR] cannot find symbol: class ...
```

**Solutions:**

1. **Java version**: Verify Java 21 is active:
   ```bash
   java --version
   # Expected: openjdk 21.x ...
   ```

2. **Maven version**: Verify Maven 3.9+:
   ```bash
   mvn --version
   ```

3. **Build order**: Build from the project root (not a subdirectory):
   ```bash
   cd Event-Driven-Agentic-State-Machine
   mvn clean install -DskipTests
   ```

4. **Dependency resolution**: If dependencies fail to download:
   ```bash
   mvn clean install -DskipTests -U
   ```

5. **Test failures**: Skip tests for initial build:
   ```bash
   mvn clean install -DskipTests
   ```

### Issue: Service fails to start with "Kafka connection refused"

**Symptoms:**
```
Caused by: org.apache.kafka.common.errors.TimeoutException:
Timeout expired while fetching topic metadata
```

**Solutions:**

1. Wait for Kafka to be ready (health check):
   ```bash
   docker compose logs kafka | tail -20
   # Look for: "started (kafka.server.KafkaServer)"
   ```

2. Restart the service after Kafka is fully up.

3. Check bootstrap servers config matches `localhost:9092`.

### Issue: Memory service fails with "PostgreSQL connection refused"

**Symptoms:**
```
Cannot create PooledConnection: Connection to localhost:5432 refused
```

**Solutions:**

1. Ensure PostgreSQL container is running:
   ```bash
   docker compose ps postgres
   ```

2. Verify the `docker` profile is active:
   ```bash
   mvn spring-boot:run -pl edasm-memory-service \
     -Dspring-boot.run.profiles=docker
   ```

3. Check PostgreSQL logs:
   ```bash
   docker compose logs postgres | tail -20
   ```

---

## 3. Runtime Troubleshooting

### Issue: Events are accepted but nothing happens downstream

**Symptoms:** Ingestion returns 202, but state/contex/reasoning services show no activity.

**Troubleshooting Steps:**

1. **Check Kafka topics exist:**
   ```bash
   docker compose exec kafka kafka-topics \
     --list --bootstrap-server localhost:9092
   ```

2. **Check consumer groups:**
   ```bash
   docker compose exec kafka kafka-consumer-groups \
     --bootstrap-server localhost:9092 --all-groups --describe
   ```

3. **Verify events are published:**
   ```bash
   docker compose exec kafka kafka-console-consumer \
     --bootstrap-server localhost:9092 \
     --topic edasm.ingress.events \
     --from-beginning --max-messages 5
   ```

4. **Check service logs for each service** — look for consumer assignment and processing:
   ```bash
   # State service logs
   docker compose logs state-service  # (if containerized)
   # Or check terminal output if running locally
   ```

5. **Verify services are connected to the same Kafka cluster** — all services must use the same `spring.kafka.bootstrap-servers`.

### Issue: Services consume events but lag is increasing

**Symptoms:** Consumer lag grows over time.

**Solutions:**

1. Check if consumer is stuck on a poison event (check logs for retries).
2. If a poison event is detected, it should be routed to `edasm.dlq`. Check the DLQ:
   ```bash
   docker compose exec kafka kafka-console-consumer \
     --bootstrap-server localhost:9092 \
     --topic edasm.dlq --from-beginning --max-messages 10
   ```
3. Trigger DLQ replay to reprocess:
   ```bash
   curl -X POST http://localhost:8081/v1/dlq/replay
   ```
4. Scale consumers if needed by increasing concurrency in `KafkaConsumerConfig`.

### Issue: Session ordering is violated

**Symptoms:** Events for the same sessionId are processed out of order.

**Root Causes:**

1. **Missing sessionId**: Ensure every event includes a non-null `sessionId`.
2. **Wrong partition key**: Verify the Kafka producer keys by `sessionId`.
3. **Multiple consumer instances with same group ID**: Each partition is consumed by exactly one consumer in a group. If ordering is critical, ensure all events for a session land in the same partition (which happens when keyed by `sessionId`).
4. **Cross-partition operations**: State and memory operations are scoped by `sessionId`. Ensure your code does not merge events from different sessions.

---

## 4. Kafka & Messaging

### Q: What are the default Kafka topics?

| Topic | Partitions | Replication | Purpose |
|-------|-----------|-------------|---------|
| `edasm.ingress.events` | 3 | 1 | Raw ingested events |
| `edasm.state.transitions` | 3 | 1 | State change events |
| `edasm.context.events` | 3 | 1 | Assembled context |
| `edasm.actions.commands` | 3 | 1 | Action intents |
| `edasm.actions.observations` | 3 | 1 | Action outcomes |
| `edasm.memory.summarization` | 3 | 1 | Summarization triggers |
| `edasm.dlq` | 1 | 1 | Dead-letter queue |

Topics are auto-created by Kafka (set `KAFKA_CFG_AUTO_CREATE_TOPICS_ENABLE=true` in docker-compose).

### Q: Can I add custom topics?

Yes. To add a custom topic:

1. Add it to `EdasmTopicsProperties.java`:
   ```java
   private String customTopic = "edasm.custom.events";
   ```
2. Create a `NewTopic` bean in the service's Kafka config.
3. Reference it as `edasm.topics.custom-topic` in `application.yml`.

### Q: How do I increase Kafka partitions for scaling?

Modify the `NewTopic` bean in the service's Kafka configuration:

```java
@Bean
public NewTopic ingressEventsTopic() {
    return TopicBuilder.name(topics.getIngressEvents())
        .partitions(48)    // Increase from default
        .replicas(3)       // Increase for HA
        .build();
}
```

**Note:** Changing partitions after topic creation requires using the Kafka admin CLI or accepting that only new partitions will be available on the new setting.

### Q: Events end up in the DLQ. What should I do?

**Common reasons:**
1. **Invalid state transition**: The event attempted an illegal transition.
2. **Version conflict**: The expected state version didn't match (retry exhausted).
3. **Deserialization failure**: Payload format mismatch.

**Recovery steps:**
1. Examine the DLQ message to understand the failure:
   ```bash
   docker compose exec kafka kafka-console-consumer \
     --bootstrap-server localhost:9092 \
     --topic edasm.dlq --from-beginning --max-messages 1
   ```
2. Fix the underlying issue (e.g., update event format, adjust state machine rules).
3. Trigger replay:
   ```bash
   curl -X POST http://localhost:8081/v1/dlq/replay
   ```
4. Monitor replay progress and check no new DLQ messages appear.

---

## 5. Memory Service

### Q: Working memory returns empty after storing data

**Checklist:**
1. **Verify the `docker` profile is active** — without it, the service uses in-memory mocks that reset on restart.
2. **Check Redis connectivity** — ensure `REDIS_HOST` and `REDIS_PORT` environment variables are correct.
3. **TTL expiration** — default TTL is 3600 seconds (1 hour). Pinned keys bypass TTL.
4. **Session ID mismatch** — verify you're using the same `sessionId` for store and retrieve.

### Q: Episodic memory queries are slow

**Solutions:**
1. Ensure the `sessionId` column is indexed in PostgreSQL:
   ```sql
   CREATE INDEX IF NOT EXISTS idx_episodic_session ON episodic_memory(session_id);
   ```
2. Use pagination with `limit` and `offset` parameters.
3. Check `max-results` config: `edasm.memory.episodic.max-results: 100`.
4. Archive old records beyond the retention period.

### Q: Semantic (pgvector) search returns no results

**Checklist:**
1. **Verify pgvector extension is installed:**
   ```sql
   SELECT * FROM pg_extension WHERE extname = 'vector';
   ```
2. **Check embedding dimension matches** — the stored embeddings must have the same dimension as the search query.
3. **Verify metadata filters** — if using filters, ensure the metadata field exists and has the expected structure.
4. **Check for empty embeddings table** — verify data was stored:
   ```sql
   SELECT COUNT(*) FROM semantic_memory;
   ```
5. **Cosine similarity threshold** — the default threshold might be too strict. Adjust in the service config.

### Q: Memory service stores data but it disappears after restart

The default profile (without `docker`) uses in-memory storage with no persistence. To persist data:

```bash
mvn spring-boot:run -pl edasm-memory-service \
  -Dspring-boot.run.profiles=docker
```

With the `docker` profile:
- Working memory → Redis (persistent if RDB/AOF is configured)
- Episodic memory → PostgreSQL (persistent to disk)
- Semantic memory → PostgreSQL + pgvector (persistent to disk)

---

## 6. State Machine & Concurrency

### Q: What happens when two events for the same session arrive simultaneously?

EDASM uses **optimistic concurrency control** to handle concurrent events:

1. Both events are consumed by the same partition consumer (guaranteed by Kafka session-keyed partitioning).
2. The first event reads state version N, transitions successfully, and writes version N+1.
3. The second event reads state version N, tries to transition with expected version N, and **fails** because the current version is now N+1.
4. The second event is retried (with backoff) — on retry it reads version N+1 and proceeds.
5. If retries are exhausted, the event is sent to the DLQ.

**This means:**
- No data corruption or lost updates.
- Some events may experience latency under contention.
- Retry configuration can be tuned: `maxRetries`, `backoffInterval`.

### Q: Can I add custom states and transitions?

The state machine is configurable. To add custom states:

1. Define new state values (enum or string constants).
2. Define valid transitions from each state.
3. Register in the state machine configuration:

```yaml
edasm:
  state:
    states:
      - CUSTOM_STATE_A
      - CUSTOM_STATE_B
    transitions:
      - from: CUSTOM_STATE_A
        to: CUSTOM_STATE_B
        allowed: true
```

### Q: How do I handle long-running state transitions?

Long-running operations should be delegated to Temporal workflows (action service). The state machine itself should only track state metadata, not execute the operation. The pattern is:

```
State: ACTION_PENDING
  → Action service executes Temporal workflow
  → Action completes → emits observation event
  → State machine transitions to ACTION_COMPLETED
```

---

## 7. Reasoning & LLM

### Q: How do I switch from simulated to a real LLM provider?

Configure the provider in `edasm-reasoning-service/src/main/resources/application.yml`:

```yaml
edasm:
  reasoning:
    provider:
      simulated:
        enabled: false      # Disable simulated adapter
      webhook:
        url: https://api.openai.com/v1/chat/completions
        headers:
          Authorization: Bearer sk-...  # Or use env variable
```

**For more providers:** Implement the `LLMProviderAdapter` interface and register it as a Spring bean. The `ReasoningOrchestratorService` selects the active provider based on configuration.

### Q: How does token budget work?

The token budget (`edasm.reasoning.token-budget`, default 4096) limits the maximum tokens sent to the LLM in a single request. The context assembly service enforces this budget by:

1. Calculating the total tokens of all candidate context items.
2. If the total exceeds the budget, applying truncation precedence:
   - Pinned working memory items always included first
   - Then highest-relevance semantic matches
   - Then recent episodic summaries
   - Finally, truncate lowest-relevance items

### Q: The simulated LLM is too simple. Can I customize it?

Yes. Modify `SimulatedLLMProviderAdapter.java` to change the deterministic responses. The simulated adapter can be customized to:

- Return different responses based on `eventType` or `sessionId`
- Inject simulated delays for latency testing
- Produce specific `ActionIntent` structures for testing downstream services

### Q: How do I handle LLM errors (timeout, rate limiting)?

The reasoning service has a configurable fallback strategy:

```yaml
edasm:
  reasoning:
    provider:
      fallback-strategy: failover   # Options: failover, retry, fail_fast
    timeout: 30000                  # 30 seconds
    max-retries: 3
```

- **failover** — Try secondary provider if primary fails
- **retry** — Retry the same provider with backoff
- **fail_fast** — Immediately return error (for testing)

---

## 8. Action Execution & Temporal

### Q: Temporal workflows are not executing

**Checklist:**
1. **Is Temporal running?**
   ```bash
   docker compose ps temporal
   curl http://localhost:8088  # Temporal UI
   ```

2. **Is the worker registered?** Check Temporal UI → Task Queues → `edasm-action-queue` → Worker count should be > 0.

3. **Are action commands being published?** Check the `edasm.actions.commands` topic:
   ```bash
   docker compose exec kafka kafka-console-consumer \
     --bootstrap-server localhost:9092 \
     --topic edasm.actions.commands \
     --from-beginning --max-messages 5
   ```

4. **Check Temporal logs:**
   ```bash
   docker compose logs temporal | tail -50
   ```

### Q: How do I view workflow history?

**Option 1: Temporal UI** (http://localhost:8088)
- Navigate to Workflows → Search by Workflow ID or sessionId
- Click on a workflow to view full history, events, and activity results

**Option 2: Temporal CLI:**
```bash
docker compose exec temporal temporal workflow show \
  --workflow-id <workflow-id> \
  --namespace default
```

### Q: How do I configure retry policies?

In `ActionActivitiesImpl.java`, configure activity options:

```java
ActivityOptions options = ActivityOptions.newBuilder()
    .setTaskQueue("edasm-action-queue")
    .setStartToCloseTimeout(Duration.ofSeconds(30))
    .setRetryOptions(RetryOptions.newBuilder()
        .setInitialInterval(Duration.ofSeconds(1))
        .setMaximumInterval(Duration.ofSeconds(60))
        .setBackoffCoefficient(2.0)
        .setMaximumAttempts(5)
        .build())
    .build();
```

### Q: Can I add compensation workflows?

Yes. Temporal supports compensation via `Saga` or explicit compensation activities:

```java
// In ActionExecutionWorkflowImpl.java
public ActionResult execute(ActionCommand command) {
    try {
        // Execute primary activities
        activities.validateRequest(command);
        activities.executeMainAction(command);
        return ActionResult.success();
    } catch (Exception e) {
        // Execute compensation
        activities.compensate(command);
        return ActionResult.failure(e.getMessage());
    }
}
```

---

## 9. Observability & Monitoring

### Q: How do I view traces?

Traces are exported via OpenTelemetry OTLP. To view them, you need a trace backend:

1. **Add Jaeger or Tempo to docker-compose.yml:**
   ```yaml
   jaeger:
     image: jaegertracing/all-in-one:latest
     ports:
       - "16686:16686"   # UI
       - "4318:4318"     # OTLP HTTP receiver
   ```

2. **Point the tracing endpoint to Jaeger:**
   ```yaml
   edasm:
     observability:
       tracing:
         endpoint: http://jaeger:4318
   ```

3. **View traces at** http://localhost:16686

### Q: Where can I find Prometheus metrics?

Each service exposes metrics at `/actuator/prometheus`. Add Prometheus to your stack:

```yaml
# docker-compose.yml addition
prometheus:
  image: prom/prometheus:latest
  ports:
    - "9090:9090"
  volumes:
    - ./prometheus.yml:/etc/prometheus/prometheus.yml

grafana:
  image: grafana/grafana:latest
  ports:
    - "3000:3000"
```

**Sample `prometheus.yml` scrap config:**
```yaml
scrape_configs:
  - job_name: 'edasm'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets:
        - 'host.docker.internal:8080'   # Ingress
        - 'host.docker.internal:8081'   # State
        - 'host.docker.internal:8082'   # Context
        - 'host.docker.internal:8083'   # Action
        - 'host.docker.internal:8084'   # Reasoning
        - 'host.docker.internal:8085'   # Memory
```

### Q: How do I set correlation headers on requests?

Set these HTTP headers on ingress requests:

| Header | MDC Key | Description |
|--------|---------|-------------|
| `X-Trace-Id` | `traceId` | Distributed trace identifier |
| `X-Session-Id` | `sessionId` | Session identifier |
| `X-Correlation-Id` | `correlationId` | End-to-end correlation |

Example:
```bash
curl -X POST http://localhost:8080/v1/events \
  -H "X-Trace-Id: my-unique-trace-id" \
  -H "X-Session-Id: session-123" \
  -H "X-Correlation-Id: corr-001" \
  ...
```

### Q: Some logs are missing MDC context

The `MdcLoggingFilter` sets MDC on the reactive context for WebFlux requests. Ensure:

1. You're sending requests through the ingress HTTP endpoint.
2. The `MdcLoggingFilter` bean is active (it's auto-configured by `edasm-observability`).
3. For non-HTTP paths (e.g., Kafka consumers), MDC is populated differently. Kafka consumer interceptors should propagate context from message headers.

---

## 10. Performance & Scaling

### Q: What is the maximum throughput?

Throughput depends on:
- **Kafka partition count** — More partitions = more parallel consumers
- **LLM provider latency** — The main bottleneck in the reasoning step
- **State contention** — Hot sessions with high event rates may experience version conflicts

Initial capacity assumptions: **10,000 events/minute** with 5,000 concurrent sessions.

### Q: How do I scale services horizontally?

1. **Identify bottleneck service** — Check queue lag per topic:
   ```bash
   docker compose exec kafka kafka-consumer-groups \
     --bootstrap-server localhost:9092 \
     --group <group-id> --describe
   ```

2. **Increase Kafka partitions** for the topic being consumed:
   ```java
   TopicBuilder.name(topic).partitions(48).build()
   ```

3. **Scale service instances** — Run multiple instances behind a load balancer. Each instance picks up different partitions.

4. **Separate worker pools** — In production, run context/reasoning workers separately from state workers.

### Q: How do I reduce state version conflicts?

Version conflicts happen when multiple events for the same session arrive faster than the state machine can process them.

**Solutions:**
1. **Reduce consumer concurrency per session** — Ensure events for a session land in the same partition (already guaranteed by key=sessionId).
2. **Implement event batching** — Batch small events into a single state transition.
3. **Increase retry backoff** — Less aggressive retries reduce contention.
4. **Optimize state operation latency** — Ensure Redis is colocated (low latency).

### Q: Memory usage is growing. How do I manage it?

| Tier | Management Strategy |
|------|-------------------|
| Working Memory | Reduce default TTL, unpin stale keys, limit per-session size |
| Episodic Memory | Set shorter retention (90 days default), archive to cold storage |
| Semantic Memory | Set shorter retention (180 days default), prune low-quality embeddings |

**Redis memory:** Set `maxmemory` and eviction policy:
```yaml
# docker-compose.yml
redis:
  command: redis-server --maxmemory 512mb --maxmemory-policy allkeys-lru
```

---

## 11. Common Error Codes

### HTTP API Errors

| HTTP Status | Error Code | Meaning | Resolution |
|-------------|-----------|---------|------------|
| 400 | `MISSING_EVENT_TYPE` | `eventType` field is required | Add `eventType` to request body |
| 400 | `MISSING_SESSION_ID` | `sessionId` field is required | Add `sessionId` to request body |
| 400 | `MISSING_PAYLOAD` | `payload` field is required | Add `payload` to request body |
| 400 | `INVALID_PAYLOAD_STRUCTURE` | Payload is not a valid JSON object | Ensure payload is a JSON object |
| 400 | `SCHEMA_VALIDATION_FAILURE` | Payload doesn't match expected schema | Check event type schema requirements |
| 500 | `KAFKA_PUBLISH_FAILURE` | Could not publish to Kafka topic | Check Kafka connectivity and broker status |
| 500 | `INTERNAL_ERROR` | Unexpected server error | Check service logs for details |

### State Machine Errors

| Log Message | Meaning | Resolution |
|------------|---------|------------|
| `Version conflict: expected N got M` | State version mismatch | Auto-retried. If persistent, check for duplicate events or concurrent modification |
| `Invalid transition from X to Y` | Transition not allowed in state machine config | Add the transition to configuration, or check event flow |
| `Poison event redirected to DLQ` | Event could not be processed after retry exhaustion | Check DLQ message content, fix event, trigger replay |

### Kafka Client Errors

| Error | Meaning | Resolution |
|-------|---------|------------|
| `TimeoutException` | Connection to Kafka broker failed | Wait for Kafka to start; check network connectivity |
| `AuthorizationException` | Not authorized to topic | Check Kafka ACL configuration |
| `SerializationException` | Message serialization failure | Check payload format matches expected schema |
| `RecordTooLargeException` | Message exceeds max size | Reduce payload size or increase `max.message.bytes` |

### Temporal Errors

| Error | Meaning | Resolution |
|-------|---------|------------|
| `WorkflowExecutionAlreadyStarted` | Workflow with same ID already exists | Use unique workflow IDs or idempotency keys |
| `ActivityTimeout` | Activity didn't complete within timeout | Increase timeout or check external dependency |
| `ServiceOperationFailure` | Temporal server connection issue | Check Temporal server health and network |

### Memory Service Errors

| Error | Meaning | Resolution |
|-------|---------|------------|
| `Connection refused` (Redis) | Redis is down or unreachable | Check `docker compose ps redis`; verify `REDIS_HOST` |
| `Connection refused` (PostgreSQL) | PostgreSQL is down or unreachable | Check `docker compose ps postgres`; verify `POSTGRES_HOST` |
| `Empty embedding` | Embedding vector is null or empty | Ensure `embedding` field is populated with a non-empty array |
| `Dimension mismatch` | Search embedding dimension != stored embedding dimension | Use the same embedding model for all operations |

---

## Quick Diagnostic Commands

```bash
# 1. Check all middleware
docker compose ps

# 2. Check middleware logs
docker compose logs kafka | tail -20
docker compose logs postgres | tail -20
docker compose logs redis | tail -20
docker compose logs temporal | tail -20

# 3. Verify Kafka topics
docker compose exec kafka kafka-topics \
  --list --bootstrap-server localhost:9092

# 4. Check Kafka consumer groups
docker compose exec kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 --all-groups --describe

# 5. Test ingress
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -d '{"eventType":"diagnostic.ping","sessionId":"diag-001","payload":{"msg":"healthcheck"}}'

# 6. Check all service health
for port in 8080 8081 8082 8083 8084 8085; do
  echo "Service on :$port: $(curl -s -o /dev/null -w '%{http_code}' http://localhost:$port/actuator/health)"
done

# 7. Check DLQ
docker compose exec kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic edasm.dlq --from-beginning --timeout-ms 5000 --max-messages 10

# 8. Memory service check
curl -X POST http://localhost:8085/v1/memory/working/diag-001 \
  -H "Content-Type: application/json" \
  -d '{"content":"diagnostic entry","pinned":true}'
curl http://localhost:8085/v1/memory/working/diag-001

# 9. Temporal UI
open http://localhost:8088