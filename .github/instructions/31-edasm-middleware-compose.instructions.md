---
applyTo: "docker-compose.yml"
---
# EDASM Middleware Compose Instructions

Purpose:
- Keep local middleware topology reproducible and aligned with ARCHITECTURE.md.

Required service posture:
- Preserve core middleware dependencies: Kafka, Redis, PostgreSQL+pgvector.
- Add Temporal and observability services where the implementation phase requires them.
- Keep service naming clear and stable for local developer workflows.

Operational rules:
- Every service should define health checks when feasible.
- Prefer explicit image tags over floating latest tags.
- Use persistent volumes for stateful services where data continuity matters.
- Keep ports, environment variables, and network aliases explicit.

Resilience and usability:
- Startup should remain one-command for developers.
- Avoid hidden coupling between services via implicit defaults.
- Ensure config changes preserve deterministic local behavior and test reproducibility.

Security baseline:
- Do not hardcode production secrets.
- Use safe defaults suitable for local development only.
