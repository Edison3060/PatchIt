# Phase 04B assessment

Session 08 covers JR-071 through JR-080 on `work/patchit-phase-04`, stacked on unmerged Phase 03. JR-071 and JR-076 are DONE inventories. JR-072 through JR-075 and JR-077 through JR-080 are IN REVIEW. Across Phase 04, 4 inventories are DONE and the other 16 steps are IN REVIEW.

## Changes and decisions

- The mapper resolves only explicit tenant and issuer bindings against the exact opaque reference. Unmatched and conflicting findings retain provenance. Distinct ticket candidates use the original finding ID and the durable asset ID.
- The preview reads a complete validated file and returns aggregate counts and scoped provenance IDs or a fixed, actionable rejection. The preview service and React view are internal components. The public upload and an operator review route await the approved producer and authorization design.
- The parser bounds the CVSS decimal scale before canonical expansion. PostgreSQL 16 numeric permits 16,383 fractional digits. The same magnitude bound prevents extreme scaled zero values from reaching the journal. Normal supported scores retain the existing canonicalization.
- The initial real Spring startup failed on a final repository. The next successfully initialized web-server run exposed a final audit service. The three repository and service classes that require proxy eligibility are now subclassable. Existing transaction, SQL, and security configuration applies.
- The guarded JUnit test starts the normal Spring entry point only against a fresh loopback database with the explicit session test prefix. It enables the internal importer for the test context, runs the original SQL journal regression and verifies actual transactional replay and rollback.

## Executed checks

| Check | Result |
|---|---|
| `sh scripts/test_session08.sh`, OpenJDK 21.0.13 | 16 asset mapping and 16 preview assertions passed. Includes ambiguity, namespace isolation, provenance, second-record rejection and decimal scale boundaries. |
| `npm --prefix frontend test`, Node 24.22.3 | 24 passed, including four preview contract/UI tests and real React server rendering. |
| `npm --prefix frontend run build` and `npm --prefix frontend run lint` | Both passed. |
| `mvn -f backend/pom.xml test`, Maven 3.9.11, PostgreSQL 16.14, Spring Boot 4.1.2 | Two JUnit tests passed, including nine configuration assertions and the guarded real Spring/PostgreSQL journal test. Flyway applied V1–V4 to a fresh database. An unauthenticated import attempt returned HTTP 401 and the journal remained empty. Concurrent internal imports produced one batch, one payload, two candidate rows and zero tickets. A changed replay and an injected second-row database failure left those counts unchanged. The prior guarded SQL fixture passed inside the disposable database. |
| `sh scripts/test_session07_parser.sh` and `sh scripts/test_session07_service.sh` | 34 parser, 30 fake-service and 20 JDBC-construction assertions passed. |
| `tests/session07/check_*.py` with jsonschema 4.26.0 and rfc3339-validator 0.1.4 | 9 valid field checks, 13 malformed JSON Schema rejections, four journal checks and 19 static SQL/source markers passed. The first attempt lacked the optional date-time format dependency and accepted an invalid calendar date. |
| Local Chromium preview attempt | Chromium failed at startup because the execution environment denied its process-singleton socket. React server-render tests completed separately. Browser review remains open. |

The integration run set `PATCHIT_TEST_DATABASE_URL` to a newly created `jdbc:postgresql://127.0.0.1:<port>/patchit_test_session08_<suffix>` database under the local test principal `patchit_test`. The disposable cluster used local trust authentication and was shut down after the test. The environment's OpenJDK module used Java 21 source/target flags because its release archive was absent. Maven ran from its cached dependency repository after an initial proxy resolution failure. Surefire required an explicit writable JVM temp directory. The initial exact HTTP expectation was 403. The real response was 401, the expected unauthenticated status in the final test.

Sources reviewed on 2026-11-22 are the [Spring proxy reference](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html) and the [PostgreSQL 16 numeric documentation](https://www.postgresql.org/docs/16/datatype-numeric.html).

## Phase gate and handoff

PR #4 remains draft. Phase 03 acceptance, signed JudgeIt data and trust rules, DEC-03 operator grants, binding ownership and audit, browser and authenticated HTTP acceptance, mandatory CI and independent security review remain open. Fresh Flyway migration does not verify checksum history on an existing V2 database. Reconcile INT-001 through INT-009 and the applied migration history before release.

Readiness is READY WITH PROVISIONAL INTEGRATION for a separately initiated Session 09, JR-081 through JR-090. Stack `work/patchit-phase-05` on the unmerged Phase 04 branch when Session 09 begins. Start at JR-081. Rollback is a source revert on the unmerged branch. A database with applied migrations requires separate migration planning.
