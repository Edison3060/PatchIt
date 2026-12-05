# Session 21 authorization evidence

JUnit Console 6.0.3 ran Session21AuthorizationTest on Spring Boot 4.1.2 and a fresh loopback PostgreSQL 17.12 database. Flyway applied V1–V19 and validated the schema on the second application startup. The fixtures contain only synthetic data. Use PATCHIT_TEST_SESSION21_URL for a fresh session21 database and PATCHIT_TEST_SESSION21_PASSWORD for its test credential, then select Session21AuthorizationTest from backend/. The test owns the synthetic tenant setup.

| Expected | Observed |
|---|---|
| Local authenticated asset and ticket reads return scoped data | HTTP 200, expected asset ID |
| Administrator sees only local monthly posture | HTTP 200, local tenant ID |
| Authorized ticket start records one transition | HTTP 204, local IN_PROGRESS, foreign TRIAGE, one local audit row |
| Import unchanged on identical replay | Same journal batch, exact raw bytes and immutable JudgeIt finding ID |
| Ordinary or downgraded role cannot download | Empty HTTP 404 with no-store |
| Foreign and absent resources give equivalent responses | Empty 404 on preview ticket details, matching denials on asset detail with no foreign identifier |
| Missing CSRF or unavailable import routes deny requests | HTTP 403 and unchanged journal, ticket, verification and audit fingerprint |
| Request sizes and rate have visible server-side boundaries | 4097-byte form returned empty 413. In a fresh filter window, 30 requests succeeded and request 31 returned empty 429 with Retry-After 60 |
| Foreign tenant or malformed import and an unselected verifier write nothing | Snapshot equality and bounded import/verification diagnostics. The selected independent verifier then resolved the ticket |

The first JUnit harness attempts uncovered a classpath mismatch, shared-database test order dependency and a need to start PostgreSQL within the same isolated command runner. The corrected test run passed 2/2. Maven test-compile passed with Java 21.0.13.1. The inherited Maven Surefire test goal did not reach execution because plugin dependencies could not be resolved.

Public filename handling, a real signed producer file, independent review and Phase 10 acceptance remain open.
