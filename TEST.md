# EDASM Testing Standard (AI-Ready)

## 1. Scope And Outcome

This standard defines how EDASM verifies Release 1 behavior.

Required outcome:

- 100 percent requirement coverage: every in-scope FR and AC has executable tests.
- Feature-first confidence: behavior is proven mainly through integration and end-to-end tests.
- Unit-with-mocks is limited to complex logic that cannot be efficiently proven by higher-level tests.

---

## 2. Non-Negotiable Rules

1. No requirement is done until mapped tests pass.
2. Feature tests are the default. Mock-heavy tests are the exception.
3. Stateful dependencies must be tested with real runtime behavior via Testcontainers.
4. External HTTP dependencies are mocked at system boundaries via WireMock.
5. Tests must be deterministic, isolated, and CI-reproducible.
6. Failing or missing traceability is treated as a release blocker.

---

## 3. Test Suite Mix (Target)

- Integration + end-to-end: 70 to 80 percent
- Component + contract: 15 to 20 percent
- Unit (mock-assisted): 5 to 10 percent

Rationale:

- EDASM correctness depends on event ordering, persistence semantics, retries, and workflow boundaries; these require system-level verification.

---

## 4. Canonical Test Structure

Directory layout:

- src/test/java/com/edasm/ingress/unit
- src/test/java/com/edasm/ingress/component
- src/test/java/com/edasm/ingress/integration
- src/test/java/com/edasm/ingress/e2e
- src/test/java/com/edasm/ingress/contract
- src/test/resources/testdata
- src/test/resources/wiremock

Naming:

- Unit: *UnitTest
- Component: *ComponentTest
- Integration: *IntegrationTest
- End-to-end: *E2ETest
- Contract: *ContractTest

---

## 5. Requirement Traceability (100 Percent Coverage)

Maintain machine-checkable traceability for every release.

Minimum fields per test mapping:

- requirementId
- acceptanceCriteriaId
- testClass
- testMethod
- testType
- tags

Suggested manifest file:

- src/test/resources/coverage/requirements-coverage.yaml

Example:

```yaml
- requirementId: FR-001
  acceptanceCriteriaId: AC-001.1
  testClass: IngestE2ETest
  testMethod: shouldCreateCanonicalEnvelope
  testType: e2e
  tags: [ingress, canonical]
```

Gate rule:

- Release fails if any in-scope FR or AC lacks a mapping or mapped tests fail.

---

## 6. Dependency Testing Policy

### 6.1 Use Testcontainers

Required for:

- Kafka: key routing, partition behavior, per-session ordering
- Redis: working memory and OCC support behavior
- PostgreSQL plus pgvector: episodic append-only semantics and semantic retrieval

Execution rules:

- Pin image versions.
- Reuse containers per class where safe; reset data per test.
- Fail fast on container startup errors.

### 6.2 Use WireMock

Required for:

- External HTTP APIs outside EDASM ownership
- Retry, timeout, and compensation error simulation

Execution rules:

- Verify request payload, headers, idempotency key, and call count.
- Include positive and negative stubs (2xx, 4xx, 5xx, timeout, malformed response).

### 6.3 Never Mock These In Feature Tests

- Kafka, Redis, PostgreSQL behavior
- Internal service integration paths being validated in the scenario

---

## 7. Unit Test Policy (Strict Exception)

Unit tests using mocks are allowed only if all are true:

1. Logic is complex and mostly pure.
2. Edge-case combinatorics are high.
3. Equivalent confidence is not practical via integration or e2e alone.
4. A corresponding feature test exists for the business behavior.

Allowed examples:

- Transition guard decision matrix
- Deterministic ranking and truncation logic
- Policy evaluators with dense branching

Disallowed examples:

- Controller happy path already validated by integration or e2e
- Repository behavior dependent on SQL or transaction semantics
- Messaging guarantees (keying and ordering)

---

## 8. Mandatory E2E Coverage Per Feature

Each major feature flow must include:

1. Happy path
2. Validation rejection path
3. Concurrency or version conflict path (stateful features)
4. Dependency failure and recovery path
5. Replay or idempotency path (event-driven features)

Minimum assertions across E2E suites:

- Canonical envelope correctness
- Session ordering invariants
- State version monotonicity and stale-write rejection
- Memory correctness across working, episodic, and semantic tiers
- Retry and compensation outcomes
- Trace and metric emission for the flow

---

## 9. Test Data And Determinism

- Keep fixtures under src/test/resources/testdata.
- Use stable identifiers and controlled timestamps in assertions.
- Avoid snapshot-only verification for critical behavior.
- Store schema-versioned fixtures when contracts evolve.
- Use privacy-safe sample data only.

---

## 10. AI-Driven Development Conventions

To support autonomous test generation and maintenance:

1. One requirement-focused scenario per test method.
2. Use explicit Arrange, Act, Assert structure.
3. Add requirement tags in test metadata or display names.
4. Prefer behavior assertions over implementation details.
5. Keep tests idempotent and parallel-safe.

Recommended tags:

- req:FR-xxx
- ac:AC-x.x
- layer:unit|component|integration|e2e|contract
- domain:ingress|routing|state|memory|action|observability|security

---

## 11. CI Quality Gates

Mandatory gates:

1. test phase: unit + component pass
2. verify phase: integration + e2e + contract pass
3. 100 percent requirement coverage manifest validation passes
4. No skipped tests on release branches without explicit waiver
5. Changed features trigger impacted e2e suites

Flakiness control:

- Quarantine only with owner, root-cause ticket, and expiry date.
- Quarantined tests do not count toward release acceptance.

---

## 12. Pull Request Acceptance Checklist

Every PR must include:

1. Impacted FR and AC IDs
2. Added or updated mapped tests
3. Coverage manifest updates
4. Justification for any new mock-based unit tests
5. Evidence of regression runs for impacted flows

---

## 13. EDASM Baseline Tooling

- JUnit 5 and Spring Boot Test
- Testcontainers: Kafka, Redis, PostgreSQL
- WireMock for external HTTP boundaries
- Awaitility for async assertions where required

Next recommended implementation step:

- Add requirements-coverage.yaml and CI validation script to hard-enforce 100 percent requirement coverage.
