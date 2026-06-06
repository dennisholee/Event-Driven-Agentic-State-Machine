# EDASM Product Requirements Document

## 1. Document Control

- Product: EDASM (Event-Driven Agentic State Machine)
- Version: 1.0
- Date: 2026-06-01
- Owner: Product Owner
- Audience: Product, Engineering, AI, Platform, Security, SRE, QA
- Status: Ready for AI-driven development (Release 1 scope)

---

## 2. Executive Summary

EDASM is a production-grade AI orchestration platform for building stateful, event-driven, session-consistent AI agents.

This PRD defines the first product release scope to move teams from experimental agent prototypes to reliable production operation with deterministic state management, tiered memory, safe action execution, and enterprise governance.

---

## 3. Problem Statement

Most AI applications fail in production because they:

- lose context across long or delayed interactions,
- cannot safely execute multi-step actions,
- lack deterministic state behavior under concurrency,
- offer limited replay, auditability, and incident recoverability,
- do not provide operational controls expected by enterprise teams.

EDASM solves these gaps by introducing event-driven control loops, explicit state transitions, and memory governance policies as first-class product capabilities.

---

## 4. Vision, Mission, and Product Promise

Vision:

- Make AI agents operationally trustworthy, context-accurate, and enterprise-scalable.

Mission:

- Enable teams to deploy production AI agents that continuously adapt, execute safely, and remain auditable.

Product promise:

- Never lose session continuity.
- Never mutate critical state without deterministic checks.
- Never execute side effects without controls, traceability, and recovery paths.

---

## 5. Goals and Non-Goals

### 5.1 Goals

- G1: Provide session-sticky, ordered, event-driven orchestration.
- G2: Deliver tri-tier memory with relevance filtering and bounded context assembly.
- G3: Support safe multi-step action execution with retries and compensation.
- G4: Provide observability and governance suitable for enterprise operations.
- G5: Enable AI-driven development with measurable quality and policy controls.

### 5.2 Non-Goals

- NG1: Act as a foundation model hosting platform.
- NG2: Replace existing enterprise systems of record.
- NG3: Enable unrestricted autonomous actions without policy guardrails.

---

## 6. Personas and Primary Jobs To Be Done

### Persona A: Product Team (AI Experience Builders)

Jobs:

- Launch AI workflows that remain accurate over long-running sessions.
- Monitor business outcomes and iterate quickly.

### Persona B: Platform and Backend Engineering

Jobs:

- Build scalable orchestration services with consistent behavior.
- Operate and evolve event-driven pipelines safely.

### Persona C: AI Engineering

Jobs:

- Design memory and context strategies that improve model quality.
- Evaluate summarization and reflection impacts over time.

### Persona D: SRE and Security

Jobs:

- Enforce reliability, privacy, and compliance controls.
- Investigate incidents through replayable and auditable traces.

---

## 7. Key Use Cases In Scope

- UC1: Multi-step customer support automation
- UC2: Incident response co-pilot
- UC3: Sales and revenue operations assistant
- UC4: Regulated process guidance
- UC5: Internal knowledge and workflow agent
- UC6: AI-driven engineering orchestration

Common workflow pattern for all in-scope use cases:

1. Ingest event or user input.
2. Route to session-sticky processing.
3. Transition state deterministically.
4. Assemble bounded context from tri-tier memory.
5. Generate model decision or action intent.
6. Execute action safely.
7. Emit observation and reflect.

---

## 8. Functional Requirements

### 8.1 Event Ingestion and Canonical Envelope

- FR-001: System shall accept external inputs through API and streaming channels.
- FR-002: System shall normalize all inbound payloads to a canonical event envelope.
- FR-003: System shall attach session, correlation, causation, and trace metadata.

Acceptance criteria:

- AC-001.1: In integration tests of 10,000 accepted inputs, 100 percent generate exactly one canonical event with a unique eventId.
- AC-001.2: In negative tests, 100 percent of events missing required metadata are rejected with HTTP 4xx and a machine-readable error code.

### 8.2 Session-Sticky Routing and Ordered Processing

- FR-004: System shall route events by session key to preserve per-session ordering.
- FR-005: System shall support horizontal scaling without cross-session state contamination.

Acceptance criteria:

- AC-002.1: In a load test with at least 1,000 events per session across 100 concurrent sessions, per-session ordering violations are zero.
- AC-002.2: In the same load profile, at least 90 percent of non-keyed sessions show parallel processing overlap across workers.

### 8.3 Deterministic State Management

- FR-006: System shall enforce explicit state transitions with version checks.
- FR-007: System shall reject invalid or stale transitions.
- FR-008: System shall emit state transition events for lifecycle traceability.

Acceptance criteria:

- AC-003.1: In concurrency tests with at least 50 parallel writers per hot session, stateVersion is strictly monotonic with zero lost updates.
- AC-003.2: For forced version conflicts, 100 percent of transitions either succeed within configured retry limits or fail with a policy-defined terminal error.

### 8.4 Tri-Tier Memory

- FR-009: System shall maintain working memory for immediate context.
- FR-010: System shall persist episodic interaction history.
- FR-011: System shall maintain semantic memory for long-term retrieval.

Acceptance criteria:

- AC-004.1: For reference test sessions, working memory includes all policy-priority items from the latest 20 turns with zero stale overwritten entries.
- AC-004.2: In write-read validation, episodic records are append-only with zero in-place updates and are queryable by sessionId with P95 query latency less than or equal to 300 ms.
- AC-004.3: Semantic retrieval returns top-k ranked results and enforces all requested metadata filters with 100 percent filter correctness in test fixtures.

### 8.5 Context Assembly and Relevance Policy

- FR-012: System shall compute relevance scores for candidate context items.
- FR-013: System shall enforce token budget limits during prompt assembly.
- FR-014: System shall apply deterministic truncation precedence.

Acceptance criteria:

- AC-005.1: In 5,000 prompt assembly runs, zero assembled prompts exceed the configured token budget.
- AC-005.2: For identical input and policy version, assembled context hash matches in 100 percent of replay runs.

### 8.6 Summarization and Reflection

- FR-015: System shall trigger summarization when context thresholds are reached.
- FR-016: System shall trigger reflection periodically and on key observation changes.
- FR-017: Reflection shall emit strategy adaptation signals.

Acceptance criteria:

- AC-006.1: For threshold-triggered sessions, 100 percent of summarization events include source event range, source count, and summary identifier.
- AC-006.2: 100 percent of reflection outputs include goal delta, plan recommendation, and numeric confidence in the range [0,1].

### 8.7 Action Execution and Recovery

- FR-018: System shall execute tool actions through durable workflows.
- FR-019: System shall support retries, timeout policies, and compensation paths.
- FR-020: Side-effecting activities shall be idempotent and auditable.

Acceptance criteria:

- AC-007.1: In fault-injection tests for transient errors, at least 99 percent of eligible actions recover within configured retry/time budget.
- AC-007.2: For partial-failure scenarios with defined rollback, 100 percent execute the mapped compensation workflow and emit an auditable outcome event.

### 8.8 Observability, Reliability, and Governance

- FR-021: System shall expose traces from ingress through action completion.
- FR-022: System shall expose operational metrics for lag, latency, error, and token usage.
- FR-023: System shall support dead-letter handling and replay operations.
- FR-024: System shall log prompts and actions with redaction policies.

Acceptance criteria:

- AC-008.1: Production and pre-production include dashboards with SLO availability, P95 latency, queue lag, DLQ rate, and error rate; each dashboard refreshes at intervals less than or equal to 60 seconds.
- AC-008.2: In replay drills, selected sessions are reconstructed end-to-end with event count parity at 100 percent and ordering parity at 100 percent.

### 8.9 Security and Privacy

- FR-025: System shall enforce authenticated and authorized ingress.
- FR-026: System shall redact sensitive data before semantic indexing.
- FR-027: System shall enforce tenant-scoped retrieval and access controls.

Acceptance criteria:

- AC-009.1: In authorization tests, 100 percent of unauthorized requests are denied and produce an audit record with principal, action, and timestamp.
- AC-009.2: In DLP validation scans, zero unredacted Class A payloads are present in semantic index tables.

### 8.10 Integration Interoperability and Reasoning Execution Modes

- FR-028: System shall expose integration adapters and contracts for external agent frameworks and event producers via canonical ingress interfaces.
- FR-029: System shall support streaming reasoning as default and optional speculative execution mode under policy control.

Acceptance criteria:

- AC-010.1: In compatibility tests, at least two external integration adapters successfully publish canonical events with full required metadata.
- AC-010.2: Streaming mode is enabled by default and can be toggled per environment without code changes.
- AC-010.3: When speculative mode is enabled, execution remains policy-gated and preserves deterministic state transition and audit requirements.

---

## 9. Non-Functional Requirements

- NFR-001 Availability: 99.9 percent monthly for ingress path.
- NFR-002 Latency: P95 event-to-state-transition less than or equal to 2.0 seconds.
- NFR-003 Context assembly: P95 less than or equal to 600 ms.
- NFR-004 Model round trip: P95 less than or equal to 4.0 seconds.
- NFR-005 Dead-letter ratio: less than 0.1 percent of processed events.
- NFR-006 Scalability: support initial 5,000 concurrent active sessions.
- NFR-007 Auditability: full lifecycle traceability from input to action outcome.
- NFR-008 Data retention: enforce product retention baseline by memory tier.

---

## 10. Scope by Release

### Release 1 (MVP Foundation)

In scope:

- Event ingestion, canonical envelope, session routing
- Deterministic state transitions with version checks
- Basic tri-tier memory plumbing
- Context assembly with token budget enforcement
- Core observability, dead-letter, and replay baseline

Out of scope:

- Advanced domain solution templates
- Multi-provider adaptive optimization
- Cost-aware dynamic model routing

Priority for Release 1:

- P0: FR-001 through FR-014, FR-018 through FR-024, FR-025 through FR-027
- P1: FR-015 through FR-017, FR-028

### Release 2 (Context Quality and Action Intelligence)

In scope:

- Production summarization and reflection workflows
- Durable action workflow templates with compensation
- Extended quality benchmarks and governance reporting

Priority for Release 2:

- P0: FR-015 through FR-017
- P1: FR-029, cost-aware dynamic model routing, and extended policy optimization

### 10.1 Requirement-to-Release Allocation

- R1: FR-001 through FR-014, FR-018 through FR-028
- R2: FR-015 through FR-017, FR-029, plus advanced optimization capabilities

### 10.2 AI Development Work Package Boundaries

WP-1 Event and Routing Foundation:

- Scope: FR-001 through FR-005
- Done when: AC-001.x and AC-002.x pass in CI integration and load suites

WP-2 Deterministic State and Core Memory:

- Scope: FR-006 through FR-011
- Done when: AC-003.x and AC-004.x pass with concurrency and storage validation

WP-3 Context Quality Controls:

- Scope: FR-012 through FR-014
- Done when: AC-005.x pass with deterministic replay artifacts

WP-4 Action Execution and Recovery:

- Scope: FR-018 through FR-020
- Done when: AC-007.x pass with fault-injection evidence

WP-5 Reliability, Governance, Security:

- Scope: FR-021 through FR-027
- Done when: AC-008.x and AC-009.x pass with operational evidence

---

## 11. Dependencies

Technical dependencies:

- Java 21 runtime and Spring Boot stack
- Kafka, Redis, PostgreSQL with vector extension
- Workflow engine for durable action execution
- Observability stack for tracing and metrics

Organizational dependencies:

- Security policy sign-off for data handling and redaction
- Platform readiness for containerized middleware
- Test environments with load and replay tooling

Contract and artifact dependencies:

- Event contract source of truth: ARCHITECTURE.md section 10 and adopted ADR set
- Product behavior source of truth: PRODUCT.md
- Architecture constraints source of truth: ARCHITECTURE.md
- Decisions source of truth: wiki/decisions/ADR-001 through ADR-005

---

## 12. Risks and Mitigations

- Risk R1: Context quality degradation under long sessions
  - Mitigation: deterministic truncation policy, summarization triggers, quality tests

- Risk R2: Hot-key contention in state transitions
  - Mitigation: OCC conflict telemetry, partition strategy tuning, retries with bounds

- Risk R3: Action side effects causing inconsistent outcomes
  - Mitigation: idempotency keys, retry class matrix, compensation workflows

- Risk R4: Vendor lock-in and semantic drift in embeddings
  - Mitigation: provider abstraction, dual-index rollout, benchmark gates

- Risk R5: Operational complexity and incident response burden
  - Mitigation: standard dashboards, DLQ procedures, replay runbooks

---

## 13. Success Metrics

Business metrics:

- Session task completion rate
- Cycle time reduction for target workflows
- Human intervention rate reduction

Platform metrics:

- P50 and P95 event-to-outcome latency
- Prompt budget violation rate
- Dead-letter ratio
- Retry success rate
- Reflection-driven plan correction rate

Quality metrics:

- Hallucination incidence proxy from review audits
- Retrieval relevance score trend
- Deterministic replay pass rate

---

## 14. Test and Validation Strategy

- Unit validation for state transition rules and relevance scoring
- Integration validation for end-to-end event loop
- Load validation for concurrent sessions and lag behavior
- Fault-injection validation for retries, timeouts, and compensation
- Security validation for authz, redaction, and tenant isolation
- Replay validation for incident timeline reconstruction

Exit criteria for release readiness:

- All P0 acceptance criteria passed
- NFR targets met in pre-production
- Operational runbooks reviewed and approved
- Security controls validated and signed off

AI-driven execution gates:

- Gate A (Design): every implementation task must declare mapped FR and AC IDs before coding starts.
- Gate B (Build): each merged PR must include automated evidence for referenced AC IDs.
- Gate C (Runtime): each release candidate must include load, fault-injection, and replay evidence for P0 scope.
- Gate D (Sign-off): Product Owner and SRE sign off only when P0 AC and NFR evidence is complete.

---

## 15. Rollout Plan

1. Internal pilot with one controlled use case and limited tenants.
2. Expand to two additional use cases after stability gates pass.
3. General availability after reliability and governance criteria sustain for two release cycles.

Rollback strategy:

- Feature flags for summarization, reflection, and advanced action paths
- Controlled fallback to reduced automation mode

---

## 16. Open Questions

- OQ-001: Final numeric RTO and RPO targets by environment.
- OQ-002: Initial model provider selection and fallback criteria.
- OQ-003: Priority order for first production use case vertical.
- OQ-004: Required compliance mappings by target domain.
- OQ-005: Cost guardrails per tenant and workflow class.

### 16.1 Provisional Decisions to Unblock Release 1

- D-001 (for OQ-001): Use provisional recovery objectives for R1 implementation planning.
  - RTO: 4 hours for production, 8 hours for pre-production
  - RPO: 15 minutes for production, 60 minutes for pre-production

- D-002 (for OQ-002): Use one primary model provider and one validated fallback provider via adapter abstraction.
  - Provider choice is environment-configured and does not change FR scope.

- D-003 (for OQ-003): Use UC1 Multi-step customer support automation as the first production vertical.

- D-004 (for OQ-004): Use SOC 2-aligned controls and privacy-by-design baseline for R1.

- D-005 (for OQ-005): Use provisional cost guardrails for R1.
  - Per-tenant monthly budget cap enforced by alerting
  - Per-workflow token and retry budget thresholds enforced by policy

Decision governance:

- These provisional decisions are valid for R1 execution and must be ratified or revised before GA sign-off.

---

## 17. Requirement Traceability Matrix

- RTM-001: G1 maps to FR-001 through FR-008, NFR-001, NFR-002, NFR-006.
- RTM-002: G2 maps to FR-009 through FR-017, NFR-003, NFR-008.
- RTM-003: G3 maps to FR-018 through FR-020, NFR-007.
- RTM-004: G4 maps to FR-021 through FR-027, FR-029, NFR-001, NFR-005, NFR-007, NFR-008.
- RTM-005: G5 maps to FR-012 through FR-017, FR-021 through FR-024, FR-028, quality metrics.

---

## 18. Definition of Product Done

EDASM release is considered done when:

- In-scope functional requirements are implemented and validated.
- Non-functional targets are met in pre-production with representative load.
- Observability and governance controls are operational.
- Security and privacy controls are verified.
- Pilot use case achieves baseline success metrics and stakeholder sign-off.

AI-driven development readiness checklist:

- P0/P1 priorities are explicitly defined.
- Every in-scope FR is mapped to a release.
- Acceptance criteria are measurable and automated where possible.
- Work package boundaries and done conditions are defined.
- Provisional decisions exist for all open blockers that affect execution order.
