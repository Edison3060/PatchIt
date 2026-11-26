# Session 16 review

Phase 08 continues from `8914caf781f54224c6c5bb3db5d0c14fe19ebe48` and stacks on unmerged Phase 07 at `4e6036198793757a34f077fe211203f0e6fd6a5b`. [Draft PR #8](https://github.com/Edison3060/PatchIt/pull/8)

| JR | Status | Evidence |
|---|---|---|
| JR-151 | DONE | Inventoried workflow, verdicts, existing source replay rules and JudgeIt's opaque handoff. |
| JR-152 | IN REVIEW | Provisional recurrence contract and valid and invalid fixtures. Reviewer approval is pending. |
| JR-153 | IN REVIEW | V18 adds an immutable recurrence record anchored to passing verification and a ticket transition audit. |
| JR-154 | IN REVIEW | New recurring evidence returned a verified ticket to work. UUID, JudgeIt finding, SLA and histories were preserved. |
| JR-155 | IN REVIEW | Wrong verifier, foreign tenant, stale/reused evidence and conflicting source replay were refused. The race recorded one transition and injected failure rolled back cleanly. |
| JR-156 | DONE | Inventoried the existing in-memory risk policy and the durable scope, approval and expiry requirements. |
| JR-157 | IN REVIEW | Provisional risk command contract with fixtures. Policy and reviewer approval are pending. |
| JR-158 | IN REVIEW | V19 persists a separate append-only exception and its audit under a tenant-scoped designated approver. |
| JR-159 | IN REVIEW | The exception was active at approval, inactive at expiry and renewed only on fresh approval. The accepted ticket stayed open and retained its SLA. |
| JR-160 | IN REVIEW | Missing, wrong and revoked approvers, invalid reasons, wrong owners and invalid expiry were rejected. Concurrent approvals wrote once. Failed persistence left no audit or suppression. |

## Reproduction

- On OpenJDK 21.0.13.1, Maven 3.9.11 `dependency:build-classpath` resolved the repository POM's dependency classpath. The normal Maven lifecycle hit a resources-plugin resolution error in this environment. ECJ 3.42.0 compiled all main and test sources using `-21 -g -proc:none -parameters -encoding UTF-8` and reported three inherited warnings. JUnit Console 6.0.3 ran `execute --class-path <classes,backend resources,dependency classpath> --scan-class-path=<classes> --details summary` from `backend`. On Spring Boot 4.1.2 and PostgreSQL 16.16 with Flyway V1–V19, the full rerun passed **50/50** with zero skips, exit 0. The first full run was 48/50 because the import migration assertion ended at V17 and the existing single-table verification truncate now reached PostgreSQL's foreign-key protection before the trigger. The corrected test covers V19 and tests the trigger using both related tables.
- The real database suites use fresh loopback databases under the existing Session 08, 09, 14 and 15 environment guards. The new tests are in `io.muzoo.ssc.patchit.service.RetestDatabaseTest`, which uses the Session 15 guard and the synthetic Session 13 JudgeIt fixture. The negative checks include actual Spring transaction rollback and scoped debug output without tenant, ticket or evidence fields.
- A separately provisioned PostgreSQL database migrated to Flyway target 17. A synthetic tenant, account, asset, batch, resolved ticket at revision zero and audit were seeded. Flyway ran just V18 and V19 and validated. Original ticket identity, source finding ID, state, revision and audit count were preserved. The new tables had zero rows.
- `python3 scripts/check_session16_contracts.py` on jsonschema 4.26.0 passed the four expected fixture outcomes. Session 11, 13, 14 and 15 contract checks also passed. Eleven inherited smoke scripts passed using the Java 21 compiler module with workspace temporary files. The scripts were test_domain, test_session02, test_phase02_offline, test_session04_offline, test_session05_jdk, test_session06_jdk, test_session06_negative_jdk, test_session06_audit_isolated, test_session07_parser, test_session07_service and test_session08.
- Node 24.22.3 and npm 11.19.1 ran `npm test` (**25/25**), `npm run build` and `npm run lint`, all exit 0.
- PostgreSQL 16 documentation checked on 2026-11-26 informed the row-lock order and local relational constraints. [Explicit locking](https://www.postgresql.org/docs/16/explicit-locking.html) · [Constraints](https://www.postgresql.org/docs/16/ddl-constraints.html)

## Phase acceptance

All 20 Phase 08 JRs have been assessed across Sessions 15 and 16. Operational grants, recurrence authority and evidence custody require DEC-03/04. Risk reason privacy, maximum duration, ticket-revision scope and recertification are provisional under DEC-07. Recurrence is disabled by default and the risk service is unregistered. Release work still needs legacy Awaiting Retest reconciliation, signed JudgeIt tenant binding, broader SLA and GaugeIt aggregation review, applied V2 checksum review, browser/TLS evidence, required CI and independent security review. Phase 08 stays draft and unmerged with no deployment.

Readiness is READY WITH PROVISIONAL INTEGRATION once the controller saves the next assignment. Session 17 begins at JR-161 on Phase 09, stacked on this unmerged Phase 08 branch, when separately initiated. For unapplied draft changes, rollback is a Git revert. An applied migration requires a separately reviewed forward change.
