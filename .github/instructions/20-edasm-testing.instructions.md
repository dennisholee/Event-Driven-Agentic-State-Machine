---
applyTo: "src/test/**/*"
---
# EDASM Testing Path Instructions

Testing policy is mandatory and defined by TEST.md.

Non-negotiable test rules:
- Feature-first testing is required.
- 100 percent requirement coverage is required for in-scope FR and AC items.
- Missing requirement-to-test mapping is a release blocker.
- Unit tests with mocks are allowed only for complex pure logic.

Default test strategy:
- Prefer integration and end-to-end tests for behavioral confidence.
- Use Testcontainers for Kafka, Redis, PostgreSQL, and other stateful dependencies.
- Use WireMock only for external HTTP boundaries.
- Do not mock internal EDASM integrations in feature tests.

Required scenario coverage for major feature flows:
- happy path
- validation failure
- conflict or concurrency behavior (if stateful)
- dependency failure and recovery
- replay or idempotency

Authoring conventions for AI-generated tests:
- One requirement-focused scenario per test method.
- Use explicit Arrange, Act, Assert sections.
- Add requirement tags (req:FR-xxx, ac:AC-x.x, layer:..., domain:...).
- Assert behavior and invariants, not implementation details.

Data and determinism:
- Use deterministic fixtures and controlled timestamps where assertions depend on time.
- Keep reusable fixtures in src/test/resources/testdata.
- Avoid snapshot-only assertions for critical behavior.

Definition of done for test changes:
- Tests pass locally and in CI phases.
- Requirement mapping is updated.
- New tests increase or preserve feature coverage.
