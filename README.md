# EDASM (Event-Driven Agentic State Machine) Phase 1 Implementation

This repository implements the EDASM platform — a production-grade AI orchestration platform for building stateful, event-driven, session-consistent AI agents.

## Architecture Overview

```
Ingress → Kafka → State → Context → Reasoning → Action → Kafka
```

The full event loop: external events are ingested via HTTP, routed by session key through Kafka, processed through deterministic state transitions, context assembly with token budget enforcement, LLM reasoning with provider fallback, and durable action execution.

## Implemented Modules

| Module | Port | Description | FR Coverage |
|--------|------|-------------|-------------|
| `edasm-ingress-service` | 8080 | HTTP/WebSocket ingress, canonical envelope, adapter pattern | FR-001–005 |
| `edasm-state-service` | 8081 | Deterministic state machine, OCC, Kafka consumer | FR-006–008 |
| `edasm-context-service` | 8082 | Context assembly, relevance scoring, token budget enforcement | FR-012–014 |
| `edasm-reasoning-service` | 8084 | LLM abstraction, provider fallback, action intent emission | FR-015–017 |
| `edasm-action-service` | 8083 | Action execution with retry/compensation | FR-018–020 |
| `edasm-memory-service` | 8085 | Tri-tier memory (working/Redis, episodic/JDBC, semantic/pgvector) | FR-009–011 |
| `edasm-common` | — | Shared contracts, exceptions, policy models | — |

## Prerequisites

- Java 21
- Maven 3.9+
- Docker and Docker Compose

## Quick Start

### 1. Start Middleware

```bash
docker compose up -d
```

This starts: Kafka (KRaft), Redis, PostgreSQL 16 + pgvector, **Temporal Server** (port 7233), and **Temporal UI** (http://localhost:8088).

### 2. Build All Services

```bash
mvn clean install -DskipTests
```

### 3. Verify Ingestion Path

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "user.message.received",
    "sessionId": "session-123",
    "tenantId": "tenant-a",
    "payload": {"text": "hello"},
    "metadata": {"channel": "web"}
  }'
```

Expected: HTTP `202 Accepted` with generated `eventId`, `sessionId`, and `topic`.

## Run Tests

```bash
mvn test
```

## Middleware Services

| Service | Port | Purpose |
|---------|------|---------|
| Kafka | 9092 | Event bus with session-keyed partitioning |
| Redis | 6379 | Working memory (hot session state) |
| PostgreSQL | 5432 | Episodic + semantic memory (pgvector) |
| Temporal | 7233 | Durable workflow engine |
| Temporal UI | 8088 | Workflow visibility dashboard |

## Configuration

Each service's configuration is in `src/main/resources/application.yml`. Key settings:

- **Kafka topics** — Prefix `edasm.topics.*` in each service
- **Reasoning provider** — `edasm.reasoning.provider.simulated.enabled=true` for simulated LLM (default), or configure `edasm.reasoning.provider.webhook.url` for a real provider
- **Memory budgets** — `edasm.reasoning.token-budget` and memory retention policies
