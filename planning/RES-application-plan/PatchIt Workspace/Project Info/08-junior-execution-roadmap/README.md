# PatchIt — Junior Builder Execution Manual (240 ordered steps)

**Status:** PatchIt is **not built**. The current application directory contains Compose, Caddy and a README, not a Java backend, React frontend, migrations or CI pipeline. This is a precise 12-phase construction order, JR-001–JR-240, with four 5-task feature tracks per phase. Each JR specifies Where, Do exactly, Pass/evidence and Mistake to avoid. No work is marked DONE merely because this roadmap exists.

**Read first:** [suite master spec](../../../Suite%20-%20Master%20Spec.md), [2026 research](../../../Suite%20-%20Research%20Refresh%202026-11-02.md), [handoff contract review](../../../Suite%20-%20Handoff%20Contracts%20and%20Evidence.md), [open decisions](../../../Suite%20-%20To%20Be%20Scoped.md), [PatchIt Product Spec](../PatchIt%20-%20Product%20Spec.md), [first-pass Build Plan](../PatchIt%20-%20Build%20Plan.md), then this guide. Signed decisions override first-pass suggestions.

**Function:** PatchIt imports JudgeIt-owned, scored remediation JSON, maps source findings to durable tenant assets, tracks remediation tickets, SLA, independent retest and time-bound risk acceptance, and exports its own versioned posture-metrics.json for GaugeIt. Each app has a separate DB. Only one-way **offline JSON** between adjacent apps. No PatchIt CVSS rescoring and no direct PLogIt API.

## Ordered phases

| Phase | JR range | Detailed guide | Exit requirement |
|---|---|---|---|
| 01 | JR-001–JR-020 | [Requirements, asset semantics and contracts](01-REQUIREMENTS-ASSET-SEMANTICS-AND-CONTRACTS.md) | Lock boundaries, entity identities, risk acceptance and producer/consumer contracts before migration design |
| 02 | JR-021–JR-040 | [Build foundation and database](02-BUILD-FOUNDATION-AND-DATABASE.md) | Establish versioned independently runnable backend, frontend and data store |
| 03 | JR-041–JR-060 | [Authentication, tenant boundaries and role control](03-AUTHENTICATION-TENANT-BOUNDARIES-AND-ROLE-CONTROL.md) | No user can change another tenant's assets, tickets, SLAs or risk decisions |
| 04 | JR-061–JR-080 | [JudgeIt producer import and idempotency](04-JUDGEIT-PRODUCER-IMPORT-AND-IDEMPOTENCY.md) | Consume only an approved JudgeIt producer format and preserve all incoming evidence references |
| 05 | JR-081–JR-100 | [Durable assets, ownership and provenance](05-DURABLE-ASSETS-OWNERSHIP-AND-PROVENANCE.md) | Establish stable asset identity distinct from engagement-specific host strings |
| 06 | JR-101–JR-120 | [Remediation ticket workflow](06-REMEDIATION-TICKET-WORKFLOW.md) | Implement atomic, audited per-asset remediation with explicit legal state transitions |
| 07 | JR-121–JR-140 | [SLA clocks and escalation engine](07-SLA-CLOCKS-AND-ESCALATION-ENGINE.md) | Use authoritative time, explicit calendars and immutable breach history |
| 08 | JR-141–JR-160 | [Retest, resolution and risk acceptance](08-RETEST-RESOLUTION-AND-RISK-ACCEPTANCE.md) | Separate an engineer's claim of a fix from independent verification and time-bound risk exception |
| 09 | JR-161–JR-180 | [Boards, asset views and operator UX](09-BOARDS-ASSET-VIEWS-AND-OPERATOR-UX.md) | Let blue teams manage actual tickets with server-consistent filtering and accessible controls |
| 10 | JR-181–JR-200 | [Posture aggregation and GaugeIt export](10-POSTURE-AGGREGATION-AND-GAUGEIT-EXPORT.md) | Define exact metrics, time windows, denominators and idempotent offline export |
| 11 | JR-201–JR-220 | [Application hardening and operations](11-APPLICATION-HARDENING-AND-OPERATIONS.md) | Prove secure import, persistence, audit, accessibility and recoverability |
| 12 | JR-221–JR-240 | [Integration tests and private release](12-INTEGRATION-TESTS-AND-PRIVATE-RELEASE.md) | Only a verified real round-trip and recoverable release can close JR-240 |

## Task execution procedure

1. Locate task and approved product decision/producer fixture. If a schema, role, SLA calendar, asset ID or consumer requirement is undecided, mark BLOCKED and ask owner to sign off before implementation.
2. Create only the owner service/module and its focused tests. Candidate stack is Java/Spring Boot, React/Vite, PostgreSQL; lock exact supported versions during Phase 02. Keep existing history and no application code comments per workspace policy.
3. Verify isolated **positive + negative/race** path: tenant isolation, CSRF, idempotency, transaction, browser/accessibility and migration when relevant.
4. Record exact source SHA, test command, HTTP request, expected/actual, rollback, schema version and review in [PROGRESS-TRACKER.md](PROGRESS-TRACKER.md).
5. Pass phase gate only after rerunning earlier smoke tests and collecting explicit evidence. Code, documentation, CI, deployment and live verification have separate statuses.

Supporting docs: [ownership map](IMPLEMENTATION-FILE-MAP.md), [reference recipes](REFERENCE-RECIPES.md), [senior/debug guide](SENIOR-GUARDRAILS-AND-DEBUG-DECISIONS.md), [tracker](PROGRESS-TRACKER.md).

**Not V1:** direct inter-app network sync, automatic patch deployment, vulnerabilities rescoring, or compliance certification. These are not hidden tasks inside this roadmap.
