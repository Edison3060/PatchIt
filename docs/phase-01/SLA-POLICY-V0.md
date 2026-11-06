# JR-012 to JR-015: provisional source-SLA and verification contract

**Review status:** Internal `patchit-sla/0` contract frozen for *local synthetic tests only*. It is NOT the approved JudgeIt producer schema or the final governance register. Exact `sourceDueAt`, `slaPolicyVersion`, importer tenant and role grants require producer/owner review.

## Inputs and invariants
- Required: `contractVersion=patchit-sla/0`, tenant/ticket/finding UUIDs, source log UUID array, source policy version, `ingestedAt` UTC, and nullable `dueAt` UTC. No unknown fields. `dueAt=null` reports UNKNOWN (no guessed deadline).
- PatchIt may track deadline and SLA breaches but does not rescore severity or rewrite JudgeIt source values. At equality with dueAt clock is ON_TIME; strictly after dueAt BREACHED, including after late resolution.
- Default fail-closed pause/reopen (explicit UnsupportedOperationException) pending business-calendar and governance approval; conflicting revisions rejected before state mutation.
- Separate grants `POLICY_IMPORT`, `TICKET_WORK`, `INDEPENDENT_VERIFY`, `RISK_APPROVE`, `TICKET_READ`, and `METRICS_EXPORT` are *local test grants*, not production roles.
- Work can claim fixed, then await retest. A different verifier with verification grant and retest evidence UUID must pass to resolve. Failed retest returns to IN_PROGRESS. Risk acceptance requires approved grant, reason and expiring UTC timestamp, and never marks verified or removes source finding.
- All calls are tenant scoped; rejected actions leave state/audit unchanged in this in-memory JVM, not proof of SQL transactional enforcement.

## Fixture and executed tests
- `contracts/patchit-provisional-sla-v0.schema.json` and `contracts/fixtures/session-02/valid-sla.json`; invalid non-UTC offset and unknown version fixtures.
- `javac --release 21 -d .build backend/src/main/java/io/muzoo/ssc/patchit/domain/*.java backend/src/test/java/io/muzoo/ssc/patchit/domain/*.java`: exit 0 in local JDK21 staging.
- `java -ea -cp .build io.muzoo.ssc.patchit.domain.SlaPolicyHappyTest`: 5 checks pass, exit 0.
- `java -ea -cp .build io.muzoo.ssc.patchit.domain.SlaPolicyNegativeTest`: 6 checks pass, exit 0.
- `sh scripts/test_session02.sh`: combined 48 assertions, two schema validators with seven fixtures, exit 0 in local staging. Pushed file blob SHA matches locally tested Git blob SHA.
- Not executed: Spring endpoint/CSRF, relational SQL/locking, browser, real producer file, signed reviewer or authoritative governance approvals.

## Review/rollback
See INT-002 and DEC-05. All changes remain on `work/patchit-phase-01`; revert JR-labeled commit(s) only, no live data migration. Reviewer approval, final field mapping and real application acceptance are pending.