---
applyTo: "src/main/java/**/*.java"
---
# EDASM Java Architecture Path Instructions

Design intent for Java production code:
- Follow layered responsibilities from ARCHITECTURE.md:
  - ingress and validation
  - routing and messaging
  - state transition management
  - context assembly
  - action execution
  - observability

Required coding behavior:
- Canonicalize ingress payloads before publishing events.
- Include and propagate sessionId, correlationId, causationId, and traceId.
- Publish to Kafka using sessionId as key for per-session ordering.
- Enforce optimistic concurrency for mutable state (expectedVersion vs currentVersion).
- Reject invalid transitions explicitly and emit failure/observation events.
- Keep handlers idempotent by eventId or idempotency key.

Persistence and memory boundaries:
- Redis stores hot, short-lived working state only.
- PostgreSQL stores durable episodic timeline and state transition history.
- pgvector-backed retrieval is used for semantic memory workflows.
- Avoid mixing these concerns in one repository or service class.

Resilience and operations:
- Handle retries and timeouts with explicit policy.
- Route poison or unrecoverable events to DLQ pathways.
- Emit structured logs and metrics with sessionId, eventId, stateVersion, traceId.

Code review checklist for generated code:
- Does this preserve per-session ordering?
- Is state mutation deterministic and version-checked?
- Is the code replay-safe and idempotent?
- Are telemetry fields and events complete?
