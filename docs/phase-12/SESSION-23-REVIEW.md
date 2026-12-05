# Session 23 review

Phase 12 starts from Phase 11 commit `5d59428e633f25f176236962cdd96a5c040e7584`, which is under draft PR #11. Session 23 covers JR-221 through JR-230. JR-221 and JR-226 are DONE. The eight contract, implementation and test steps remain IN REVIEW pending authentic producer and consumer approval.

## JudgeIt to PatchIt

JudgeIt Phase 12 at `527ab4f839cda2a376d10d0777f7b6d9acb1fee2` supplies the legacy synthetic fixture, the producer-owned projection routine and the native finalized comparison fixture. See [the receiver evidence](JUDGEIT-RECEIVER.md). For repeatability, the projected bytes have SHA-256 `0d1deb76c8499d2f61ea2bd8abd04e2d691ffa5a6cf2aff5b067ff421c930ae2`. The native control has SHA-256 `aa2d35eab666e88c07346156c14c9da3f6f4f50df97f98f524d5df050209bc96`.

The guarded test imported one export with one finding and two asset references. Staging alone left the ticket count at zero. An active administrator enrolled and reviewed each asset and created a distinct ticket. The link retained the source export, finding and log UUIDs. Both source rows kept `2026-12-01T12:00:00Z` and both tickets remained in the source tenant. Replay reused the batch and both tickets. PostgreSQL contained one batch, one raw payload, two candidates, two links, two tickets and two ticket-creation audit rows.

The native version, an unknown version, wrong source application, incomplete JSON, wrong issuer, a foreign tenant and a changed deadline under the same export ID preserved the six persisted projections. The test saw the fixed debug marker and checked that the finding UUID and unbound issuer were absent from the captured output. The synthetic receiver operated through existing internal services.

## PatchIt to GaugeIt

PostgreSQL generated the export from a synthetic February 2025 cohort. It reported two eligible assets, three eligible tickets, one exposed asset, two open tickets, two verified closures, one observed SLA breach and mean verified remediation of 259200 seconds. Its finish-exclusive period and cutoff were March 1 at midnight UTC. Its stable snapshot ID was `sha256-c606a6db439e936cd51695bf8a4a6e88de0a555d75b4f84ed1208ac73049bed7`. The exact emitted bytes had SHA-256 `d85ea0ab1f62b0393efbfa49fabfe72674ca51598aa5a20b8959270349b00d59`.

The real GaugeIt parser at `2c46ab5cf37c485ede8c34b1bc814f1658fbab3e` accepted its own synthetic control and returned `INVALID_FIELDS` for the exact PatchIt output. GaugeIt head `4776882e3ef57bc06d8c69f6e2f5ad596047ecb9` retained the same reader sources. See [the consumer evidence](GAUGEIT-CONSUMER.md). The PatchIt in-memory preview accepted the same bytes once, reported a replay as `DUPLICATE`, refused a competing ID for the month with `OVERLAPPING_WINDOW` and refused an incomplete cutoff with `INVALID_CUTOFF`. The ledger held one entry. No GaugeIt persistence or publish authorization was exercised.

## Test commands and environment

- From the application root, set `PATCHIT_TEST_SESSION23_URL` to a fresh loopback `jdbc:postgresql://127.0.0.1:<port>/patchit_test_session23_<suffix>` database and supply disposable credentials for the `patchit_test` user. Run `mvn -B -ntp -f backend/pom.xml -Dtest=Session23JudgeItHandoffTest test`. With the inherited guarded databases configured as well, `mvn -B -ntp -f backend/pom.xml test` passed 39 of 40 cases and skipped the separate restored-database check. OpenJDK 21.0.13.1, Maven 3.9.14, PostgreSQL 17.12 and Flyway V1–V19. The installed JDK lacked the release symbol archive, so this run used `-Dmaven.compiler.release= -Dmaven.compiler.source=21 -Dmaven.compiler.target=21`.
- Supply an absolute writable `PATCHIT_TEST_POSTURE_EXPORT_PATH` to the same Maven run. Run `python3 scripts/check_session20_contracts.py` with that path. All seven cases passed on Python 3.12.14 and jsonschema 4.26.0. Without that path, five fixture cases passed and two application-byte cases skipped.
- Compile `fixtures/session20/GaugeItParserProbe.java` with the pinned GaugeIt parser and its five domain dependencies, Spring Context and Jackson. Run `GaugeItParserProbe <GaugeIt synthetic control> <generated PatchIt file>`. The probe exited 0 after the expected parser refusal.
- `npm ci`, `npm test` (34/34), `npm run lint`, `npm run build` and `npm audit --audit-level=high` passed on Node 24.22.3. Twelve offline shell checks and seven Python contract suites passed. The separate Session 05 HTTPS script stopped at its loopback HTTPS prerequisite. This session exercised the existing live HTTP tests and did not run separate browser or recovery rehearsals.
- The first local Maven attempts stopped at the missing release symbol archive, stale dependency proxy or unreachable database. A disposable PostgreSQL instance in the test process fixed the connection. Initial malformed-input assertions expected different diagnostic wording. The final test matched the actual refusal and checked for no mutation.
- At the earlier checkpoint JR-229, [hosted CI run 46482418137](https://github.com/Edison3060/PatchIt/actions/runs/46482418137) failed. All three jobs recorded zero steps and no runner assignment.

## Handoff and release gates

Phase 11 is pending and both repository contracts remain provisional. Keep DEC-03/04/07/08 and INT-001/003 open, including agreed schema versions, issuer and tenant binding, exact SLA and risk policies, real signed samples, GaugeIt replay and freshness decisions, privacy and evidence custody. Hosted dependency and security gates, independent review, PostgreSQL 16 recovery and release approval remain open. PatchIt owns the fixture and test checkpoints. Rollback is a revert on the draft branch with no database operation. The next safe work is independent performance, security and recovery evidence in Session 24 (JR-231–JR-240), continuing the current Phase 12 branch.
