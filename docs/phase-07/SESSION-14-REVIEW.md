# Session 14 review

**READY WITH PROVISIONAL INTEGRATION** for separately initiated Session 15, JR-141–JR-150. Phase 07 remains stacked on draft Phase 06 PR #6. Start Phase 08 from the unmerged Phase 07 tip if Phase 07 is still unmerged.

| JR | Status | Evidence |
|---|---|---|
| JR-131 | DONE | Inventoried source deadline, clock and missing outbox and approval dependencies. |
| JR-132 | IN REVIEW | Versioned local escalation policy, bounded attempts, opaque route and two fixtures. |
| JR-133 | IN REVIEW | V14 persists an idempotent per-ticket outbox under a verified tenant and exact source deadline. |
| JR-134 | IN REVIEW | PostgreSQL queued once at the threshold and acknowledged a simulated retry using the same delivery ID. |
| JR-135 | IN REVIEW | Concurrent ticks, wrong-tenant and stale receipts, exhaust cap and immutable route tested. |
| JR-136 | DONE | Inventoried SLA DTO, existing counter, policy and missing append-only reporting. |
| JR-137 | IN REVIEW | Versioned as-of report and synthetic acceptance/rejection fixtures. |
| JR-138 | IN REVIEW | V15 persists tenant and actor scope, observed intervals, deadline and distinct outcome records. |
| JR-139 | IN REVIEW | The count and timeline reconcile at the exact cutoff. A later synthetic risk outcome leaves the earlier report and breach count intact. |
| JR-140 | IN REVIEW | Reversed time, unauthorized exceptions, direct rewrite and concurrent breach observation tested without unauthorized mutation. |

## Verification

- Eclipse ECJ 3.42.0 on OpenJDK 21.0.13.1 compiled all backend Java with `-21 -g -proc:none -parameters -encoding UTF-8` using Maven 3.9.11 `dependency:build-classpath`. JUnit Console 6.0.3 ran `execute --class-path <classes, backend resources and dependencies> --scan-class-path=<classes> --details=summary` from `backend`. **36/36 passed, exit 0**, including real Spring Boot 4.1.2 HTTP regressions and four new database tests. PostgreSQL 16.16 was a disposable loopback-only instance, authenticated with its isolated test identity. Flyway 12.4.0 applied V1–V15. To rerun the database tests, provide fresh separate databases named under the guards for `PATCHIT_TEST_DATABASE_URL`, `PATCHIT_ASSET_TEST_DATABASE_URL` and `PATCHIT_SLA_TEST_DATABASE_URL`. Use `--select-class io.muzoo.ssc.patchit.service.SlaDatabaseTest` for the four Phase 07B scenarios alone.
- A separate disposable V13 database was seeded with a synthetic source finding. Flyway migrated only V14 and V15, then validated successfully. The source finding ID, digest, policy version, source event and deadline matched the seed. Both new tables were empty, with no inferred historical events or routing.
- `python3 scripts/check_session14_contracts.py` passed all four expected outcomes. The Session 11 and 13 contract checks passed too. Eleven inherited smoke scripts exited 0: `test_domain`, `test_session02`, `test_phase02_offline`, `test_session04_offline`, `test_session05_jdk`, `test_session06_jdk`, `test_session06_negative_jdk`, `test_session06_audit_isolated`, `test_session07_parser`, `test_session07_service` and `test_session08`.
- Node 24.22.3 and npm 11.19.1 ran frontend tests **25/25**, build and lint, all exit 0. The repository had no lockfile, so the initial `npm ci` failed and `npm install` was used for the local check. The generated lockfile is outside the PR changes.
- Initial local tool failures were Maven without the configured proxy and a PostgreSQL instance that exited between test calls. The final dependency resolution and database checks used the proxy and kept PostgreSQL within the test process. The compile emitted three inherited warnings. The JUnit Console run supplies backend evidence. Standalone browser/TLS, actual provider delivery and independent security review remain pending.

## Acceptance and handoff

Keep Phase 07 in draft. Phase 06 acceptance, required CI, independent security review, prior applied V2 checksums, signed JudgeIt input and tenant binding, DEC-03/04/05, effective calendars and durable authorized clock transitions, revisions, threshold and recipient approval, and real delivery idempotency remain open. The outbox has one escalation per ticket and the history has one observed source-deadline breach per ticket. A future approved model must reconcile reopen cycles, active clock cutoffs and outcome evidence. Both services remain unreachable through the application routing layer. GaugeIt aggregation remains pending and the synthetic terminal-state fixture supplies no evidence of risk-approval authority. Adoption of an actual worker/report path requires the pending security and product decisions. Existing artifact storage, broader writer access and browser/TLS gates remain open. Revert unapplied draft code as needed. An applied migration requires a reviewed forward migration.
