---
applyTo: ".github/workflows/**/*.yml"
---
# EDASM CI Workflow Instructions

Purpose:
- Enforce architecture and testing standards in CI for every pull request and release branch.

Mandatory CI gates:
- Run unit and component tests in the test phase.
- Run integration, e2e, and contract tests in the verify phase.
- Enforce requirement-traceability coverage validation (FR and AC mapping completeness).
- Block merge when required gates fail.

Pipeline behavior rules:
- Keep workflows deterministic and non-interactive.
- Pin major action versions and avoid floating latest references.
- Use explicit job names for fast triage (for example: unit, integration, e2e, coverage-traceability).
- Fail fast on build or infrastructure setup failures.

Test execution policy:
- Prefer production-like dependency checks for stateful paths.
- Run changed-feature e2e suites on pull requests.
- Run full suite on main and release branches.
- Treat skipped tests as policy exceptions requiring documented waiver.

Reporting and evidence:
- Publish test summaries and failed test artifacts.
- Persist coverage-traceability report artifacts for auditability.
- Keep logs sufficient to correlate failures by sessionId, eventId, and traceId when available.

Security and reliability:
- Do not expose secrets in logs.
- Use least-privilege permissions for workflow tokens.
- Keep retries bounded and explicit; avoid infinite retry loops.

Change control:
- Any workflow change that relaxes a gate must include explicit rationale and reviewer approval.
- Preserve backward compatibility in required checks unless explicitly planned and communicated.
