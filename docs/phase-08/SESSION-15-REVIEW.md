# Session 15 review

Phase 08 stacks on unmerged Phase 07 at `4e6036198793757a34f077fe211203f0e6fd6a5b`. Phase 07 acceptance remains open.

| JR | Status | Evidence |
|---|---|---|
| JR-141 | DONE | Verified the existing workflow, missing durable request and missing approved producer schema. |
| JR-142 | IN REVIEW | Defined the assigned-engineer command and a distinct active verifier selection. |
| JR-143 | IN REVIEW | V16 stores immutable tenant-scoped requests and atomically updates the versioned ticket and audit. |
| JR-144 | IN REVIEW | An actual imported ticket reached Awaiting Retest and replayed the same receipt. |
| JR-145 | IN REVIEW | Self-selection, missing evidence, foreign actors and stale commands were rejected. Concurrent commands wrote one request. |
| JR-146 | DONE | Verified the prior DTO and in-memory policy and the absence of durable verdict storage. |
| JR-147 | IN REVIEW | Defined method, observation and receipt timestamps, result, evidence, policy and replay rules. |
| JR-148 | IN REVIEW | V17 binds one immutable verdict to the exact tenant ticket request and selected verifier. |
| JR-149 | IN REVIEW | A passed verdict resolved the ticket once with traceable evidence and preserved the source finding ID. |
| JR-150 | IN REVIEW | A failed verdict left the ticket open. Conflicts, unauthorized actors, invalid evidence and injected persistence failure were verified. |

## Reproduction and observed results

- On OpenJDK 21.0.13.1, ECJ 3.42.0 compiled backend main and test sources with `-21 -g -proc:none -parameters -encoding UTF-8`. The classpath came from Maven 3.9.11 `dependency:build-classpath` against the repository POM. The compiler reported three inherited warnings. From `backend`, JUnit Console 6.0.3 ran `execute --class-path <classes, backend resources and dependency classpath> --scan-class-path=<classes> --details=summary`. On Spring Boot 4.1.2, PostgreSQL 16.16 and Flyway V1–V17 the expected and actual result was **43/43 passed**, zero skipped, exit 0. The focused selector is `--select-class io.muzoo.ssc.patchit.service.RetestDatabaseTest`. The new tests require `PATCHIT_RETEST_TEST_DATABASE_URL` set to a fresh loopback database named `patchit_test_session15_<lowercase alphanumerics>` with the existing disposable `patchit_test` identity. The full suite also needs the loopback Session 08, 09 and 14 databases specified in their test guards.
- A separate PostgreSQL database migrated to Flyway target 15, then seeded a synthetic tenant, membership, asset, import batch and legacy Awaiting Retest ticket at revision zero. Flyway applied V16 and V17 and validated. The expected and actual original finding ID, state and revision matched. Both new tables remained empty.
- `python3 scripts/check_session15_contracts.py` on jsonschema 4.26.0 passed all four expected fixture outcomes. The Session 11, 13 and 14 contract checks also passed. Eleven inherited smoke scripts exited 0: `test_domain`, `test_session02`, `test_phase02_offline`, `test_session04_offline`, `test_session05_jdk`, `test_session06_jdk`, `test_session06_negative_jdk`, `test_session06_audit_isolated`, `test_session07_parser`, `test_session07_service` and `test_session08`.
- Node 24.22.3 and npm 11.19.1 ran `npm test` (**25/25**), `npm run build` and `npm run lint`, all exit 0. Dependencies were installed from the existing package manifest in the disposable checkout.
- PostgreSQL 16 explicit-locking documentation informed the row-lock approach on 2026-11-26. [PostgreSQL documentation](https://www.postgresql.org/docs/16/explicit-locking.html)

## Remaining gates

The workflow is an unregistered backend prototype. DEC-03 still owns operational verifier and assignee authority. Evidence custody, allowed methods, retention and approved review policy need independent review. The existing internal transition can move an assigned ticket to Awaiting Retest without V16 evidence. The prototype declines verification of those legacy tickets, and the wider workflow needs an approved reconciliation before exposure. The local tests use synthetic data. Authentic signed JudgeIt input and tenant binding, actual GaugeIt aggregation, SLA timing and resolution reconciliation, historical V2 checksums, browser/TLS, required CI and independent security review remain open.

Independent Session 16 work can begin on the same branch after controller advancement. Keep Phase 08 draft until all 20 Phase 08 JRs and mandatory gates are assessed and accepted. Revert unapplied draft changes through Git. Review a forward migration for an applied database.
