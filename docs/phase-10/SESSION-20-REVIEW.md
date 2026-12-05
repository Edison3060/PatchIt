# Session 20 review

Phase 10 continues from `2b51ce121224d24c47fcb9541058a6ceda224bea` on top of the unmerged Phase 09 branch. [Phase 10 draft PR #10](https://github.com/Edison3060/PatchIt/pull/10) · [Phase 09 draft PR #9](https://github.com/Edison3060/PatchIt/pull/9)

| JR | Status | Work | Checkpoint |
|---|---|---|---|
| JR-191 | DONE | Inventory export inputs | `91b9bc793f966f365352e5b87d4513a99aa1e207` |
| JR-192 | IN REVIEW | Define the producer contract | `b3a8d81e76ed4143be2174a06f4a64b0d17eda88` |
| JR-193 | IN REVIEW | Implement the scoped export | `e7862e5e416e7029b2e72d5f761316668b65c080` |
| JR-194 | IN REVIEW | Verify real JSON and byte stability | `00ef43e93fde71d9cd4bf465fb89dd3803ad2936` |
| JR-195 | IN REVIEW | Verify invalid inputs and HTTP scope | `a3c83fafdd11c0c31cb7ba9ab398a2104f7693f7` |
| JR-196 | DONE | Inventory GaugeIt compatibility | `e1b1e6f2553812705918857883854ef316d4e508` |
| JR-197 | IN REVIEW | Define replay and tenant matching | `7faa360db2f5635bcd08805b0888e052016c882c` |
| JR-198 | IN REVIEW | Implement the PatchIt compatibility checker | `811c61938a11986a28e1a8c2affe28b5cfbc159a` |
| JR-199 | IN REVIEW | Round-trip the fixture and database output | `0142324b7c082db04bcf7b1f2985082c2fdb73f9` |
| JR-200 | IN REVIEW | Verify replay, overlap, tenant scope and Phase 10 regressions | Commit containing this review |

## Verification

- Compiled all backend production and test sources with ECJ 3.42.0 on OpenJDK 21.0.13.1 using `-21 -g -parameters -proc:none` and the actual Spring Boot 4.1.2, Spring Framework 7.0.10, Jackson 3.1.7, Flyway 12.4.0 and PostgreSQL JDBC 42.7.14 dependencies. The compile exited 0 with three inherited warnings. Direct Maven Central lookup failed DNS. A temporary loopback Maven mirror reached dependency resolution but did not reach tests. JUnit Console was used for the test run.
- JUnit Console 6.0.3 `execute --scan-class-path=<classes> --details summary` from `backend` passed 73/73 with zero skips and exit 0. Include main and test resources and dependencies on the classpath. The six fresh localhost databases ran PostgreSQL 16.16 with Flyway V1–V19. Set the five inherited database URL guards as defined by the test classes, plus `PATCHIT_TEST_DOWNLOAD_URL` to a fresh `patchit_test_session20_<suffix>` database and `PATCHIT_TEST_POSTURE_PASSWORD` to its disposable credentials. For the six inherited browser scenarios use `PATCHIT_TEST_CHROMIUM` with the actual Chromium 158.0.8127.0 executable and `PATCHIT_TEST_PLAYWRIGHT` with Playwright's module entry point.
- `PostureDatabaseTest` produced exact JSON with a fixed synthetic tenant and the hand-calculated population, exposure and verification totals. It checked byte stability even when observation time changed and confirmed no ledger mutation. Set `PATCHIT_TEST_POSTURE_EXPORT_PATH` to a scratch output file and pass the same path to `python3 scripts/check_session20_contracts.py`. Six Python tests passed with that path. They checked the actual bytes, the fixed fixture, duplicate replay, conflicting overlap, adjacent months and nine invalid cases with no added entry. Python 3.12.14 and jsonschema 4.26.0 were used.
- `PostureExportValidationTest` exercised real localhost HTTP. Anonymous access received 401. The default-disabled route, ordinary user and revoked session received empty 404. Empty and future month selections returned empty 400. A foreign tenant query could not change the authenticated scope. The enabled administrator got a no-store JSON attachment with unchanged bytes on retry. Report ledger fingerprints matched. Early runs exposed unsorted Jackson tree keys and a disabled-route error dispatch returning 403. Sorted tree serialization and an explicit early 404 corrected both. Setup retries also corrected the disposable PostgreSQL launcher and missing local Java runtime dependencies.
- Compiled the checked-in `fixtures/session20/GaugeItParserProbe.java` with the pinned GaugeIt parser and its `AssetRiskAggregate`, `MetricDefinition`, `MetricValue`, `MttrMetrics`, `PostureSnapshot` and `TicketTrendMetrics` source files with Spring and Jackson on the classpath. Run `GaugeItParserProbe <GaugeIt-synthetic-fixture> <PatchIt-output>`. GaugeIt's own synthetic control was accepted. Both the published PatchIt draft fixture and the actual PostgreSQL producer output returned `INVALID_FIELDS`. The checkout was read only. [Pinned GaugeIt draft](https://github.com/Edison3060/GaugeIt/tree/9d59029f1b69e69f8afcb7751e76e3a21a76641e)
- `npm --prefix frontend test` passed 34/34. The frontend production build and ESLint passed. Six inherited contract scripts for sessions 11, 13, 14, 15, 16 and 19 and eleven inherited smoke scripts through Session 08 exited 0. The smoke scripts used the installed JDK compiler module through a scratch wrapper.

## Acceptance and handoff

The producer is a default-disabled, tenant administrator preview. It exports aggregates only and has no migration or direct connection to GaugeIt. Source freshness is unverified. An unchanged projection has a stable content ID. A late change produces a new ID and is quarantined as an overlap by the local checker. Revert the Session 20 checkpoints on Phase 10 to roll back.

Phase 10 stays draft. Release gates include Phase 09 acceptance, the earlier DEC-03/04/07/08 policy and provenance debt, signed JudgeIt tenant binding, evidence custody and retention, operational grants and TLS, historical V2 checksum reconciliation, approved cohort and disclosure methodology, authentic signed GaugeIt conformance, required CI and independent review. The recommendation under DEC-08 is to keep the route disabled outside isolated review and require an explicit consumer replacement policy before refreshing an accepted month.

The next independently authorized assignment after controller advancement is Session 21, JR-201–JR-210. Stack `work/patchit-phase-11` on the unmerged Phase 10 head. No Session 21 implementation belongs to this increment.
