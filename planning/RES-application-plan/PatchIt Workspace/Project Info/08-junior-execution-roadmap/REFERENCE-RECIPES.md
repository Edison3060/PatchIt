# PatchIt reference recipes and fixtures

Pseudocode only: no code or runtime tests exist yet.

## Clean build after scaffolding

```sh
cd backend && mvn test
cd ../frontend && npm ci && npm run lint && npm run build && npm run test -- --run
```

Inspect actual committed package scripts before running.

## Idempotent import test

```text
Seed tenant T with asset key A and authorized importer.
Generate a real approved JudgeIt remediation-tasks.json fixture with finding F, sourceLogIds, CVSS and dueAt.
Import once: assert exactly one F×A ticket with local ticket UUID and preserved F/source UUIDs.
Import same exportId and content again: assert no second ticket, safe duplicate result and audit.
Change content while reusing same exportId: conflict; no silent overwrite.
Use same IDs in different tenant: enforce tenant/source namespace rather than cross-tenant merge.
```

## SLA/retest fake clock

```text
Set known UTC start/dueAt, approved calendar, source policy version and fake clock.
Move Triage→In Progress→Awaiting Retest, keeping deadline rules server-side.
Fail retest: reopen with auditable verifier and evidence, not Resolved.
Pass independent retest: resolve once, preserve history and MTTR outcome.
Apply authorized risk acceptance with expiry; advance clock past expiry, verify risk returns.
```

## Posture metrics contract

```text
Seed 3 assets, 2 findings, 2 tickets, one breach, one reopen and one accepted risk.
Freeze window start/end UTC, cutoff, denominator and MTTR definition.
Compute counts by hand and compare with PostureAggregationService.
Export JSON Schema 2020-12 fixture preserving snapshotId/methodology/exclusions.
GaugeIt re-import of same snapshot cannot double-count; overlapping windows warned/rejected.
```
