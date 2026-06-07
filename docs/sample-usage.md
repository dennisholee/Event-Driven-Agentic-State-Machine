# EDASM Sample Usage

**End-to-End Examples for Common Agent Workflows**

---

## Table of Contents

1. [Customer Support Agent](#1-customer-support-agent)
2. [Order Management Assistant](#2-order-management-assistant)
3. [Incident Response Co-pilot](#3-incident-response-co-pilot)
4. [Multi-Step Workflow with Actions](#4-multi-step-workflow-with-actions)
5. [Custom Adapter Integration](#5-custom-adapter-integration)
6. [DLQ Recovery & Replay](#6-dlq-recovery--replay)
7. [Memory Tier Operations](#7-memory-tier-operations)

---

## 1. Customer Support Agent

A complete multi-turn customer support interaction showing the full event loop.

### Scenario

A customer asks about their order status, then requests a change.

### Step 1: Initial Question

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -H "X-Trace-Id: trace-support-001" \
  -H "X-Session-Id: session-cust-456" \
  -d '{
    "eventType": "user.message.received",
    "sessionId": "session-cust-456",
    "tenantId": "acme-corp",
    "payload": {
      "text": "Where is my order #ORD-789?",
      "userId": "user-123",
      "channel": "webchat"
    },
    "metadata": {
      "source": "web_widget",
      "priority": "normal"
    }
  }'
```

**Response:**
```json
{
  "eventId": "evt-001",
  "sessionId": "session-cust-456",
  "topic": "edasm.ingress.events",
  "status": "ACCEPTED"
}
```

### Step 2: Store Working Memory (Explicit)

```bash
curl -X POST http://localhost:8085/v1/memory/working/session-cust-456 \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Customer user-123 inquiring about order ORD-789. Channel: webchat. Marked as priority: normal.",
    "pinned": true
  }'
```

### Step 3: Append Episodic Record

```bash
curl -X POST http://localhost:8085/v1/memory/episodic/session-cust-456 \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "user.query.order_status",
    "payload": {
      "orderId": "ORD-789",
      "userId": "user-123",
      "queryText": "Where is my order #ORD-789?"
    }
  }'
```

### Step 4: Simulated Reasoning Output

When the reasoning service processes the context event, the simulated LLM adapter returns a deterministic response.

Example **ActionIntent** that the reasoning service produces:

```json
{
  "actionType": "lookup_order",
  "parameters": {
    "orderId": "ORD-789",
    "includeHistory": true
  },
  "confidence": 0.92,
  "reasoning": "Customer is asking about order status. Need to look up the order and provide tracking information."
}
```

### Step 5: Check Action Status via Temporal UI

Open http://localhost:8088 in your browser. Navigate to:
- **Task Queue:** `edasm-action-queue`
- **Workflow Type:** `ActionExecutionWorkflow`
- Look for the workflow with the matching `correlationId` or `eventId`

### Step 6: Follow-up Question

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -H "X-Session-Id: session-cust-456" \
  -H "X-Causation-Id: evt-001" \
  -d '{
    "eventType": "user.message.received",
    "sessionId": "session-cust-456",
    "tenantId": "acme-corp",
    "payload": {
      "text": "Can I change the shipping address to my office instead?",
      "userId": "user-123"
    },
    "metadata": {
      "source": "web_widget"
    }
  }'
```

### Step 7: Query Episodic History

```bash
curl "http://localhost:8085/v1/memory/episodic/session-cust-456?limit=10&offset=0"
```

**Response:**
```json
[
  {
    "eventType": "user.query.order_status",
    "timestamp": "2026-06-07T10:00:00Z",
    "payload": {"orderId": "ORD-789", "userId": "user-123", "queryText": "Where is my order #ORD-789?"},
    "summary": null
  },
  {
    "eventType": "user.request.address_change",
    "timestamp": "2026-06-07T10:05:00Z",
    "payload": {"target": "shipping_address", "userId": "user-123"},
    "summary": null
  }
]
```

---

## 2. Order Management Assistant

A more complex scenario with multiple action types.

### 2.1 Create Session Context

```bash
# Store initial working memory with full session context
curl -X POST http://localhost:8085/v1/memory/working/session-order-789 \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Session for order management. User: user-456 (premium tier). Active order: ORD-789 (status: PROCESSING). Available actions: change_address, cancel_order, get_eta, upgrade_shipping.",
    "pinned": true
  }'
```

### 2.2 Send Event

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "order.action.requested",
    "sessionId": "session-order-789",
    "tenantId": "acme-corp",
    "payload": {
      "action": "upgrade_shipping",
      "orderId": "ORD-789",
      "targetService": "express",
      "reason": "Customer needs it before Friday"
    },
    "metadata": {
      "source": "mobile_app",
      "customerTier": "premium"
    }
  }'
```

### 2.3 Verify Event in Kafka

```bash
# List topics
docker compose exec kafka kafka-topics \
  --list --bootstrap-server localhost:9092

# Consume messages from ingress topic
docker compose exec kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic edasm.ingress.events \
  --from-beginning \
  --max-messages 5
```

### 2.4 Store Semantic Memory

After the order action completes, store an embedding for future retrieval:

```bash
curl -X POST http://localhost:8085/v1/memory/semantic/session-order-789 \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Customer upgraded shipping to express on order ORD-789 for Friday deadline. Premium customer.",
    "embedding": [0.01, 0.05, 0.12, 0.33, 0.87, 0.42, 0.09, 0.65, 0.22, 0.91],
    "metadata": {
      "type": "order_action",
      "action": "upgrade_shipping",
      "orderId": "ORD-789",
      "timestamp": "2026-06-07T10:10:00Z"
    }
  }'
```

### 2.5 Search Semantic Memory

```bash
curl -X POST http://localhost:8085/v1/memory/semantic/search \
  -H "Content-Type: application/json" \
  -d '{
    "embedding": [0.02, 0.04, 0.15, 0.30, 0.90, 0.40, 0.10, 0.60, 0.25, 0.88],
    "topK": 5,
    "filters": {
      "sessionId": "session-order-789",
      "type": "order_action"
    }
  }'
```

---

## 3. Incident Response Co-pilot

Demonstrates a time-sensitive, multi-step incident resolution flow.

### 3.1 Incident Reported via Webhook Adapter

```bash
curl -X POST http://localhost:8080/v1/adapters/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "source": "pagerduty",
    "body": {
      "incident_id": "INC-9876",
      "severity": "critical",
      "service": "payment-api",
      "description": "Payment API returning 503 errors",
      "affected_users": 1500
    }
  }'
```

### 3.2 Check Working Memory for Incident Context

```bash
curl http://localhost:8085/v1/memory/working/session-inc-9876
```

### 3.3 Retrieve Similar Past Incidents

```bash
curl -X POST http://localhost:8085/v1/memory/semantic/search \
  -H "Content-Type: application/json" \
  -d '{
    "embedding": [0.85, 0.12, 0.45, 0.67, 0.23, 0.91, 0.34, 0.56, 0.78, 0.01],
    "topK": 3,
    "filters": {
      "type": "incident_resolution"
    }
  }'
```

### 3.4 Verify Action Workflow via Temporal CLI

```bash
# Describe running workflows for the incident session
docker compose exec temporal temporal workflow list \
  --query "TaskQueue = 'edasm-action-queue' AND WorkflowType = 'ActionExecutionWorkflow'" \
  --namespace default
```

---

## 4. Multi-Step Workflow with Actions

Demonstrates a complex action sequence with multiple dependent steps.

### 4.1 Overview

The scenario: **Provision a new development environment** — this requires 3 sequential actions:
1. Validate request (check permissions, resource availability)
2. Create cloud resources (provision VM + network)
3. Configure environment (install dependencies, deploy baseline)

### 4.2 Send Orchestration Request

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "infra.environment.provision",
    "sessionId": "session-provision-001",
    "tenantId": "engineering",
    "payload": {
      "environment": "staging",
      "project": "order-service",
      "team": "platform",
      "resources": {
        "cpu": 4,
        "memoryGb": 16,
        "storageGb": 100
      }
    },
    "metadata": {
      "requestedBy": "user-ops-789",
      "approvalRequired": true
    }
  }'
```

### 4.3 Track Workflow Progress via Temporal UI

1. Open http://localhost:8088
2. Search for workflows with `session-provision-001` in the memo
3. Observe each activity completing in sequence:

```
Workflow: ActionExecutionWorkflow (session-provision-001)
  ├── Activity: validate_request ───→ SUCCESS
  ├── Activity: create_resources ───→ RUNNING (retry 2/3)
  └── Activity: configure_env ──────→ PENDING
```

### 4.4 View Activity Retry in Action

If an activity fails (e.g. cloud API timeout), Temporal retries with backoff:

```
Activity: create_resources
  Attempt 1: FAILED (timeout after 30s)
  Attempt 2: FAILED (timeout after 30s)
  Attempt 3: SUCCESS (after 60s backoff)
  
Workflow: Completed with compensation status: none_required
```

### 4.5 Query Final State

```bash
# Check working memory for completed state
curl http://localhost:8085/v1/memory/working/session-provision-001

# Query episodic timeline
curl "http://localhost:8085/v1/memory/episodic/session-provision-001?limit=50"
```

---

## 5. Custom Adapter Integration

### 5.1 Implementing a GitHub Webhook Adapter

Create a new adapter class in `edasm-ingress-service`:

```java
package com.edasm.ingress.adapter;

import com.edasm.common.model.CanonicalEventEnvelope;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class GitHubEventAdapter implements EventAdapter {

    @Override
    public String getType() {
        return "github";
    }

    @Override
    public CanonicalEventEnvelope adapt(Map<String, Object> raw) {
        String action = (String) raw.getOrDefault("action", "unknown");
        String repo = (String) ((Map<?, ?>) raw.getOrDefault("repository", Map.of()))
            .getOrDefault("full_name", "unknown");
        
        return CanonicalEventEnvelope.builder()
            .eventType("github." + action)
            .sessionId("github-" + repo.replace("/", "-"))
            .tenantId("github")
            .payload(raw)
            .metadata(Map.of(
                "source", "github",
                "action", action,
                "repo", repo
            ))
            .build();
    }
}
```

### 5.2 Register in AdapterRegistry (if needed)

If auto-discovery is not used, register manually:

```java
@Component
public class AdapterRegistry {
    private final Map<String, EventAdapter> adapters = new ConcurrentHashMap<>();
    
    public AdapterRegistry(List<EventAdapter> adapterList) {
        adapterList.forEach(a -> adapters.put(a.getType(), a));
    }
    
    public EventAdapter getAdapter(String type) {
        EventAdapter adapter = adapters.get(type);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for type: " + type);
        }
        return adapter;
    }
}
```

### 5.3 Test the Adapter

```bash
curl -X POST http://localhost:8080/v1/adapters/github \
  -H "Content-Type: application/json" \
  -d '{
    "action": "issues.opened",
    "repository": {"full_name": "myorg/myrepo"},
    "issue": {"title": "Bug: Login fails", "number": 42}
  }'
```

**Expected: Normalized to `CanonicalEventEnvelope` and forwarded to `edasm.ingress.events` topic.**

---

## 6. DLQ Recovery & Replay

### 6.1 Simulate a Poison Event

Send an event that will fail state validation:

```bash
curl -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "invalid.transition",
    "sessionId": "session-poison-001",
    "tenantId": "test",
    "payload": {"invalid": true},
    "metadata": {}
  }'
```

### 6.2 Check DLQ for Rejected Events

```bash
# Consume from DLQ topic
docker compose exec kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic edasm.dlq \
  --from-beginning \
  --max-messages 10
```

### 6.3 Trigger DLQ Replay

```bash
# Trigger replay of all DLQ events
curl -X POST http://localhost:8081/v1/dlq/replay
```

**Response:**
```json
{
  "status": "REPLAY_TRIGGERED",
  "replayId": "replay-001",
  "estimatedEvents": 5
}
```

### 6.4 Monitor Replay Progress

```bash
# Check DLQ service health for replay metrics
curl http://localhost:8081/actuator/prometheus | grep dlq
```

---

## 7. Memory Tier Operations

### 7.1 Complete Memory Lifecycle

Demonstrates the full lifecycle of all three memory tiers for a single session.

```bash
SESSION="session-lifecycle-001"

# 1. Working Memory: Store session start
curl -X POST "http://localhost:8085/v1/memory/working/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"content": "Session started", "pinned": true}'

# 2. Working Memory: Add turns (last 2 will auto-evict old ones)
curl -X POST "http://localhost:8085/v1/memory/working/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"content": "Turn 1: User asked about pricing", "pinned": false}'
curl -X POST "http://localhost:8085/v1/memory/working/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"content": "Turn 2: Agent responded with pricing tiers", "pinned": false}'
curl -X POST "http://localhost:8085/v1/memory/working/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"content": "Turn 3: User selected premium plan", "pinned": true}'

# 3. Working Memory: Retrieve (pinned items always present)
curl "http://localhost:8085/v1/memory/working/$SESSION"

# 4. Episodic Memory: Append records
curl -X POST "http://localhost:8085/v1/memory/episodic/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"eventType": "pricing.query", "payload": {"plan": "premium", "price": 99}}'
curl -X POST "http://localhost:8085/v1/memory/episodic/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"eventType": "subscription.created", "payload": {"subscriptionId": "sub-001"}}'

# 5. Episodic Memory: Query full history
curl "http://localhost:8085/v1/memory/episodic/$SESSION?limit=100&offset=0"

# 6. Semantic Memory: Store embeddings for key events
curl -X POST "http://localhost:8085/v1/memory/semantic/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Customer chose premium plan ($99/mo) after asking about pricing tiers",
    "embedding": [0.5, 0.3, 0.8, 0.1, 0.9, 0.4, 0.2, 0.7, 0.6, 0.0],
    "metadata": {"type": "decision", "outcome": "upgrade"}
  }'

# 7. Working Memory: Delete (end of session)
curl -X DELETE "http://localhost:8085/v1/memory/working/$SESSION"
```

### 7.2 Expected Memory Behavior

| Operation | Working Memory | Episodic Memory | Semantic Memory |
|-----------|---------------|-----------------|-----------------|
| After step 3 | 4 items: 3 turns + 1 pinned start | (empty) | (empty) |
| After step 4 | Same | 2 records appended | (empty) |
| After step 6 | Same | Same | 1 embedding stored |
| After step 7 | Cleared | Still persists | Still persists |
| Re-query step 5 | — | 2 records | — |

---

## Script: Full End-to-End Test

Save as `test-e2e.sh` for a quick smoketest:

```bash
#!/bin/bash
# EDASM End-to-End Smoketest

BASE_URL="http://localhost:8080"
MEMORY_URL="http://localhost:8085"
SESSION="smoketest-$(date +%s)"

echo "=== EDASM Smoketest ==="
echo "Session: $SESSION"

# 1. Send event to ingress
echo ""
echo ">>> 1. Sending event to ingress..."
RESP=$(curl -s -X POST "$BASE_URL/v1/events" \
  -H "Content-Type: application/json" \
  -d "{
    \"eventType\": \"test.ping\",
    \"sessionId\": \"$SESSION\",
    \"tenantId\": \"smoketest\",
    \"payload\": {\"text\": \"hello edasm\"},
    \"metadata\": {\"source\": \"smoketest\"}
  }")
EVENT_ID=$(echo $RESP | grep -o '"eventId":"[^"]*"' | cut -d'"' -f4)
echo "Event ID: $EVENT_ID"

if [ -z "$EVENT_ID" ]; then
  echo "FAILED: No eventId in response"
  exit 1
fi
echo "PASS: Event accepted"

# 2. Store working memory
echo ""
echo ">>> 2. Storing working memory..."
curl -s -X POST "$MEMORY_URL/v1/memory/working/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"content": "Smoketest session", "pinned": true}' > /dev/null
echo "PASS: Working memory stored"

# 3. Retrieve working memory
echo ""
echo ">>> 3. Retrieving working memory..."
WM=$(curl -s "$MEMORY_URL/v1/memory/working/$SESSION")
if echo "$WM" | grep -q "Smoketest"; then
  echo "PASS: Working memory retrieved"
else
  echo "FAIL: Working memory mismatch"
  exit 1
fi

# 4. Append episodic memory
echo ""
echo ">>> 4. Appending episodic memory..."
curl -s -X POST "$MEMORY_URL/v1/memory/episodic/$SESSION" \
  -H "Content-Type: application/json" \
  -d '{"eventType": "test.ping", "payload": {"text": "hello"}}' > /dev/null
echo "PASS: Episodic record appended"

# 5. Query episodic memory
echo ""
echo ">>> 5. Querying episodic memory..."
EP=$(curl -s "$MEMORY_URL/v1/memory/episodic/$SESSION?limit=10")
if echo "$EP" | grep -q "test.ping"; then
  echo "PASS: Episodic records found"
else
  echo "FAIL: No episodic records"
  exit 1
fi

# 6. Check health endpoints
echo ""
echo ">>> 6. Checking health endpoints..."
for PORT in 8080 8081 8082 8083 8084 8085; do
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" "http://localhost:$PORT/actuator/health" 2>/dev/null || echo "000")
  if [ "$STATUS" = "200" ]; then
    echo "PASS: Service on :$PORT is healthy"
  else
    echo "WARN: Service on :$PORT returned $STATUS (may not be running)"
  fi
done

echo ""
echo "=== Smoketest Complete ==="
```

---

## Quick Reference Card

### Port Map

| Service | Port | Health Check |
|---------|------|-------------|
| Ingress | 8080 | `/actuator/health` |
| State | 8081 | `/actuator/health` |
| Context | 8082 | `/actuator/health` |
| Action | 8083 | `/actuator/health` |
| Reasoning | 8084 | `/actuator/health` |
| Memory | 8085 | `/actuator/health` |
| Kafka | 9092 | — |
| Redis | 6379 | — |
| PostgreSQL | 5432 | — |
| Temporal | 7233 | — |
| Temporal UI | 8088 | — |

### Common cURL Commands

```bash
# Ingest event
curl -X POST http://localhost:8080/v1/events -H "Content-Type: application/json" \
  -d '{"eventType":"test","sessionId":"s1","payload":{"msg":"hello"}}'

# Store working memory
curl -X POST http://localhost:8085/v1/memory/working/{sessionId} \
  -H "Content-Type: application/json" -d '{"content":"...","pinned":false}'

# Append episodic
curl -X POST http://localhost:8085/v1/memory/episodic/{sessionId} \
  -H "Content-Type: application/json" -d '{"eventType":"...","payload":{}}'

# Semantic search
curl -X POST http://localhost:8085/v1/memory/semantic/search \
  -H "Content-Type: application/json" -d '{"embedding":[...],"topK":10}'

# DLQ replay
curl -X POST http://localhost:8081/v1/dlq/replay