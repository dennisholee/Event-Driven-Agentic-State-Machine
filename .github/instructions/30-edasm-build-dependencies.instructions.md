---
applyTo: "pom.xml"
---
# EDASM Build And Dependency Instructions

Purpose:
- Keep build configuration aligned with ARCHITECTURE.md and TEST.md.

Dependency and plugin rules:
- Prefer stable, production-grade versions compatible with Java 21 and Spring Boot 3.3+.
- Keep dependency additions minimal and architecture-driven.
- Avoid overlapping libraries that duplicate capabilities.
- Test libraries must stay in test scope.

Testing and quality rules:
- Preserve clear separation of test phases: unit/component in test, integration/e2e/contract in verify.
- Do not remove support for Testcontainers and WireMock from test toolchain.
- Ensure build changes do not weaken requirement-traceability enforcement.

Reliability and observability rules:
- Preserve dependency support for Kafka, Redis, PostgreSQL, and telemetry stack.
- Do not introduce libraries that bypass structured logging, tracing, or metrics conventions.

Change control:
- Any major dependency or plugin change should include rationale and migration impact.
- Keep backward compatibility unless explicitly directed otherwise.
