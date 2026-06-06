---
applyTo: "**"
---
# EDASM Global Copilot Instructions

Source of truth:
- ARCHITECTURE.md
- TEST.md
- PRD.md

Core operating rules:
- Preserve event-first design. Significant behavior changes must emit explicit events.
- Preserve session affinity. Any event routing or messaging logic must key by sessionId.
- Preserve deterministic state transitions. Use explicit version checks and reject stale updates.
- Keep memory responsibilities separated: working (Redis), episodic (PostgreSQL), semantic (pgvector).
- Keep side effects idempotent and replay-safe.

Implementation constraints:
- Prefer small, composable services and clear boundaries.
- Do not introduce hidden coupling across layers.
- Do not bypass canonical event envelope fields or tracing metadata.
- Keep changes backward compatible unless explicitly requested.

Testing and quality gates:
- Follow TEST.md as mandatory policy.
- Every feature change must include requirement-mapped tests.
- Default to integration and end-to-end validation over mock-heavy unit tests.
- Do not mark work complete if requirement coverage or traceability is missing.

When uncertain:
- Choose the option that strengthens determinism, replayability, observability, and auditability.
