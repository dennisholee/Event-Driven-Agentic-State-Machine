---
applyTo: "src/main/resources/**/*.yml"
---
# EDASM Runtime Configuration Instructions

Purpose:
- Keep service configuration aligned with event-driven, deterministic EDASM behavior.

Required configuration behavior:
- Preserve canonical topic naming and session-key routing intent.
- Keep explicit configuration for event envelope propagation fields and tracing metadata.
- Prefer explicit timeouts, retry policies, and backoff settings over implicit defaults.

State and memory boundaries:
- Keep Redis, PostgreSQL, and vector retrieval configuration logically separated.
- Do not collapse working, episodic, and semantic memory concerns into one opaque config block.

Observability:
- Keep metrics, tracing, and structured logging config enabled and environment-overridable.
- Ensure trace correlation fields remain configurable and consistent.

Safety and portability:
- Keep environment-specific values externalized via env vars or profiles.
- Avoid embedding sensitive credentials in committed config files.
- Maintain backward-compatible keys when evolving configuration contracts.
