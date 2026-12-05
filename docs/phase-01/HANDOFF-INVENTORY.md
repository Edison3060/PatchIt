# JR-016: two file-handoff ownerships inventory (2026-11-06)

## Actual repository/source observation
- `planning/RES-application-plan/Suite - Handoff Contracts and Evidence.md` (2026-11-02 draft) explicitly says Handoff 2 `JudgeIt → PatchIt` and Handoff 3 `PatchIt → GaugeIt` have not been designed as schemas.
- GitHub REST `GET /repos/Edison3060/JudgeIt/contents` and `GET /repos/Edison3060/GaugeIt/contents`, 2026-11-06: each default branch has only `.gitignore`, `AGENTS.md`, `Caddyfile`, `README.md`, `docker-compose*.yml`, `docs/`, `planning/`; no root backend/frontend or approved exporter/importer code.
- `ProvisionalJudgeItAdapter` currently accepts *PatchIt-local* `patchit-provisional/0` files, not proven real JudgeIt remediation-tasks.json. Stable finding/log source UUIDs and source severity/CVSS are producer-owned and preserved.
- `PatchIt - Product Spec.md` and Suite Master Spec assign PatchIt ownership of aggregated posture-metrics.json production; GaugeIt only consumes snapshots for leadership. Both applications have isolated storage and no direct runtime dependencies.
- Missing: JudgeIt-owned source schema and real fixture, SLA/version/provenance manifest, PatchIt final tenant/role+data model, GaugeIt consumer-approved fields, asset denominator, redaction classification/retention, MTTR definition and approved integration reviewer.

## Provisional handoff recommendation
Maintain two *separately versioned replaceable adapters*, strict import validation, no direct JudgeIt API or GaugeIt DB access. Export PatchIt-owned tenant aggregate snapshots with explicit UTC period, data cutoff and denominator. Mark completeness PROVISIONAL_UNVERIFIED and do not expose raw per-ticket evidence. Provisional fixtures validate only PatchIt's expected local behavior.

## Evidence and rollback
Inventory tested by GitHub connector reads (no local command; HTTP fetch status success) and actual source/branch inspection. No GaugeIt consuming import was executed. Versioned local schema/model validated separately JR-017 onward. Revert phase-branch JR commits only. INT-001, INT-002, INT-003 remain PENDING real interoperability.