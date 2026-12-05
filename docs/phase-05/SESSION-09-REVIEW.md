# Phase 05A assessment

Session 09 assessed JR-081–JR-090 on `work/patchit-phase-05`, based on unmerged Phase 04 at `d5fa3d83e98cf6ebbd70c5dd79063432621fa665`. [Draft PR #5](https://github.com/Edison3060/PatchIt/pull/5) targets Phase 04 [draft PR #4](https://github.com/Edison3060/PatchIt/pull/4).

| JR | Status | Checkpoint |
|---|---|---|
| JR-081 | DONE | `27d2fdc593f96787e8e532a4c54439a4c42575ec` |
| JR-082 | IN REVIEW | `96709aac6c9119242e474210fc788823e5d4b57c` |
| JR-083 | IN REVIEW | `465476e6019ab769c304ab805492fa470e8e327f` |
| JR-084 | IN REVIEW | `cf75ffa0ae079bd9930d651a46dc276957c00328` |
| JR-085 | IN REVIEW | `0a2fb40334c81cd34c0ba1f21fc4956bb0df72d3` |
| JR-086 | DONE | `8e7a182e62290723c5ab19f633f5b511cc4cadf0` |
| JR-087 | IN REVIEW | `772b1380ce4f757326651f4ce95e97a93d8fceab` |
| JR-088 | IN REVIEW | `abaeeeec2caaee09e0ced2038185678a0dc9915f` |
| JR-089 | IN REVIEW | `4798ade89df83e232a315cf118dc6e8dafb9173c` |
| JR-090 | IN REVIEW | This commit |

V5 adds tenant-unique immutable external asset keys, explicit tenant-unique aliases, server timestamps, and audit events for creation, alias addition and rename. Existing assets retain their IDs and readable projection. V6 adds a separate team directory, current team/classification/status and immutable history with the old and new tuple and actor. The service uses an active administrator from the server tenant and one transaction for writes and audit. The internal asset management flag defaults to false. The public read response and V1 owner principal retain their existing contract. No field in the new local models changes JudgeIt provenance or GaugeIt metrics.

## Executed verification

| Command | Result |
|---|---|
| `mvn -f backend/pom.xml test` | Exit 0, 8 JUnit tests, no skips. Includes six real asset tests, the real import journal regression, and configuration verification. OpenJDK 21.0.13, Maven 3.9.11, Spring Boot 4.1.2 and native PostgreSQL 16.16. Flyway applied V1–V6 in both fresh databases. |
| Asset positive and failure evidence | The same tenant UUID, asset UUID, external key and created time survived aliasing and rename. Duplicate key and concurrent alias collision produced no duplicate data or events. A foreign asset lookup and reference were denied. Direct key rewrite was rejected. An injected event constraint failure rolled back an alias and its timestamp. A same-tenant administrator transferred ownership and recorded old and new tuples and actor. The linked synthetic ticket retained its original asset, finding ID, import batch, issuer and state. A repeat transfer wrote no extra event. A normal member, revoked administrator, foreign targets and disabled internal feature were denied. An anonymous synthetic PATCH returned HTTP 401. Direct foreign team reference and history deletion failed at the database. An injected transfer audit failure rolled back the ownership update and timestamp. |
| `sh scripts/test_session07_parser.sh`, `sh scripts/test_session07_service.sh`, `sh scripts/test_session08.sh` | All exit 0. 34 parser, 30 fake service, 20 JDBC construction and 32 asset mapping/preview checks. |
| Local Draft 2020-12 fixtures and `python3 tests/session07/check_*.py` scripts | Four Session 09 fixtures matched two accepts/two rejects. Session 07 valid nine checks, invalid 13 cases, journal four checks and 19 static markers matched expectations. jsonschema 4.26.0 with rfc3339-validator 0.1.4 for the inherited date cases. |
| `npm --prefix frontend test`, `npm --prefix frontend run build`, `npm --prefix frontend run lint` | All exit 0. Node 24.22.3, 24 tests passed. Frontend manifests were installed without writing a lockfile because none exists in the tested revision. |
| Supplemental legacy migration check | PostgreSQL 17.5 WASM migrated a seeded V4 fixture through raw V5/V6 SQL. Original asset/owner IDs, label and created time were preserved. Updated time was initialized to created time, and the new metadata remained null. This supplemental test uses a different engine build from the native PostgreSQL 16 fresh migration suite. |

For the gated Maven tests, supply two fresh isolated loopback PostgreSQL databases owned by the disposable principal `patchit_test`. Set `PATCHIT_ASSET_TEST_DATABASE_URL` to a JDBC URL with database prefix `patchit_test_session09_` and `PATCHIT_TEST_DATABASE_URL` to a distinct one with prefix `patchit_test_session08_`. Both test classes check the schema is absent before startup. This run used a temporary native cluster and stopped it afterward. Maven used a writable JVM temp directory and compiler source/target 21 because the supplied runtime has the compiler module without a standalone javac or release archive. The first native start needed the embedded package's bundled library symlinks. The first isolated Session 07 invocation exited 127 without javac and succeeded using a scratch wrapper around the compiler module. No dependency, workflow or production configuration was changed to run these checks.

PostgreSQL composite uniqueness and foreign-key guidance was consulted on 2026-11-23. [PostgreSQL 16 constraints](https://www.postgresql.org/docs/16/ddl-constraints.html)

## Gates and handoff

Phase 04 is still draft and Phase 05 has ten remaining JRs. Keep DEC-03, inventory authority, signed JudgeIt export and binding, reviewer approval of local interface fields, signed ticket reassignment policy, authenticated/browser acceptance, CI and independent security review open. Validate previously applied V2 checksums and the V5 backfill plan before a real upgrade. INT-001–010 remain provisional. New source is reversible on the unmerged phase branch. A database that has applied migrations requires a forward plan.

READY WITH PROVISIONAL INTEGRATION for a separately initiated Session 10, JR-091–JR-100, on the same Phase 05 branch. The first task is to inventory the asset-to-finding association. No later step was started. No source was merged or deployed.
