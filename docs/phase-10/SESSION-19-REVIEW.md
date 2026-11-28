# Session 19 review

Phase 10 stacks on the unmerged Phase 09 head `6c3ba0c782450fd87e3ab28397fa673b2386dd95` in [draft PR #9](https://github.com/Edison3060/PatchIt/pull/9). The cohort and metric definitions are provisional under DEC-08 and INT-003.

| JR | Status | Work | Checkpoint |
|---|---|---|---|
| JR-181 | DONE | Inventory posture metric population | [9cf1559191f1](https://github.com/Edison3060/PatchIt/commit/9cf1559191f1e3f73ba3af80c6cd3bba53fa44a8) |
| JR-182 | IN REVIEW | Define provisional posture population contract | [8d8c27fbaf79](https://github.com/Edison3060/PatchIt/commit/8d8c27fbaf797d6a955b7387f97f7aeee9bf9049) |
| JR-183 | IN REVIEW | Implement tenant-scoped posture population | [f4ee8a81ef27](https://github.com/Edison3060/PatchIt/commit/f4ee8a81ef2757c39084392c89ed25feab2ddf2f) |
| JR-184 | IN REVIEW | Verify persisted posture population | [1dc6a2205736](https://github.com/Edison3060/PatchIt/commit/1dc6a22057365ba0ac2345f1dd88e9ee8b643356) |
| JR-185 | IN REVIEW | Verify empty and denied posture population reads | [a2bc19f0b7fc](https://github.com/Edison3060/PatchIt/commit/a2bc19f0b7fc136feb60e8707ee0dbf7752fcb9f) |
| JR-186 | DONE | Inventory canonical posture aggregation inputs | [8dc4c22d499f](https://github.com/Edison3060/PatchIt/commit/8dc4c22d499f7d8331bd30f6cec09ce41851aaeb) |
| JR-187 | IN REVIEW | Define provisional aggregation measures | [90e0b41d285c](https://github.com/Edison3060/PatchIt/commit/90e0b41d285c7ef77720d8d94e42e19b692166b9) |
| JR-188 | IN REVIEW | Implement tenant-scoped posture aggregation | [276487dfaf3e](https://github.com/Edison3060/PatchIt/commit/276487dfaf3e2ead6e3066619a78bb311410e274) |
| JR-189 | IN REVIEW | Verify aggregate counts and MTTR by hand | [9927469fb7da](https://github.com/Edison3060/PatchIt/commit/9927469fb7da5cf6dfce28fbad782e206f9f3041) |
| JR-190 | IN REVIEW | Verify replay, pause, expiry, repeat closure, cutoff, read consistency and absence of writes | Commit containing this review |

## Reproduction and results

- Compile backend and test sources on OpenJDK 21.0.13.1 with ECJ 3.42.0 using `-21 -g -parameters -proc:none` and the POM baseline Spring Boot 4.1.2, Spring Framework 7.0.10, Flyway 12.4.0 and PostgreSQL JDBC 42.7.14 runtime dependencies. Compilation reported three inherited warnings. Maven never reached tests. Direct resolution failed DNS, and the first loopback mirror attempt failed to connect.
- With the existing four disposable PostgreSQL test URLs and `PATCHIT_TEST_POSTURE_URL` configured, run JUnit Console 6.0.3 from `backend` using `execute --scan-class-path=<classes> --details summary` and include the project's main resources and dependencies in the classpath. The posture URL must use `127.0.0.1` and a fresh `patchit_test_session19_<suffix>` database owned by `patchit_test`. Use its disposable credentials through `PATCHIT_TEST_POSTURE_PASSWORD`. Set `PATCHIT_TEST_CHROMIUM` to the actual executable and `PATCHIT_TEST_PLAYWRIGHT` to Playwright's module entry point to enable six existing browser scenarios.
- The final suite passed 71/71, exit 0, no skips. It used PostgreSQL 16.16, Flyway V1–V19 and Chromium 158.0.8127.0. An earlier manually assembled run had six browser startup failures because the system wrapper had no executable and two debug-capture failures without JUL-to-SLF4J. Those passed on the final rerun using the actual executable and bridge. The seven new posture cases passed separately on the reviewed SQL.
- The happy fixture matches two assets, three tickets, two verified closes, one reopen, one observed breach, one unknown due, one valid risk exception and one exposed asset. The mean of four and two calendar days is 259200 seconds. The negative fixture verifies duplicate source export and ticket identity constraints, pause without inferred breach, mismatched due evidence, expired and stale-revision risk exceptions, repeated reopen/close activity, a verification exactly on the boundary, and fail-safe classification without independent evidence. Empty cohorts yield null rates. A concurrent backdated commit stayed invisible until the next read. Fingerprints for the ticket and audit ledgers matched before and after reporting.
- `npm --prefix frontend test` passed 34/34 on Node 24.22.3, and `npm --prefix frontend run build` and `npm --prefix frontend run lint` exited 0. The initial test run lacked React dependencies and was corrected with a scratch-only install. Six contract scripts (sessions 11, 13, 14, 15, 16 and 19) and eleven inherited offline smoke scripts exited 0. The JDK smoke scripts used the installed compiler module with source/target 21. The new Draft 2020-12 checker accepted two valid fixtures and rejected two invalid fixtures.
- PostgreSQL repeatable-read and transaction-time behavior verified against the official PostgreSQL 16 documentation on 2026-11-28. [Isolation](https://www.postgresql.org/docs/16/sql-set-transaction.html) · [Time functions](https://www.postgresql.org/docs/16/functions-datetime.html)

## Gate and handoff

The new services read one tenant's local ledger. They require an active administrator and produce an internal aggregate. The cohort uses whole UTC months, differentiates observation time from cutoff and explicitly identifies zero denominators. Repeated closes use the latest qualifying sample per ticket. A reopened ticket can be open at cutoff and still contribute earlier closure activity. No schema migration, HTTP endpoint, snapshot persistence or external producer is part of this increment. A development-branch revert is sufficient for rollback.

Keep the Phase 10 PR draft. Phase 09 acceptance, approved metric populations and SLA/risk policies, trusted signed JudgeIt binding, GaugeIt conformance with a genuine export, independent review and required CI remain open. Prior retest and evidence custody, retention, broader grants, production TLS and applied V2 history gates also remain.

Next independently authorized assignment after the controller advances is Session 20, JR-191–JR-200, on the same Phase 10 branch, starting with the actual export producer and consumer inventory. No implementation for that increment is included here.
