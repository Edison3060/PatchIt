# JR-024/025 — Health verification and deployment gate

Expected isolated env for verified `GET /actuator/health`: HTTP 200, `{"status":"UP"}`, only when PostgreSQL 16 responds and Flyway migrates; no leaked details. With missing `APP_SESSION_SECRET`, wrong JDBC URL, invalid env, failing database or migration, the Spring process must not report healthy; non-health routes must deny access. The checked-in JSON fixtures are synthetic, not an observed Actuator response.

Local executed 2026-11-07: `sh scripts/test_phase02_offline.sh`, exit 0; JDK21 `RequiredConfigurationSmoke` **9** checks (one valid; missing any five keys, short secret, wildcard origins and non-Postgres URL rejected); Draft2020-12 one valid response accepted, one credential-containing response rejected; Maven POM XML parsed. Test source blobs and tracked fixture hashes are in Git. This is **not** an HTTP/DB test.

Not executed because binaries/dependencies absent: `cd backend && mvn test`, `mvn spring-boot:run`, `curl -fsS http://localhost:8080/actuator/health`, real failed Postgres startup, DB/migration failure checks. Java21 was available; `mvn`, `psql`, `docker` were absent (command not found), and network package retrieval unavailable. Do not mark JR-024/025 DONE until a controlled running application shows the exact positive/negative results and independent approval is recorded.

Rollback: revert only Phase02 commits; no live data. Reviewer to verify no secrets in response and unauthorized routes denied, then run CI/security and database tests; all Phase01 integration debt remains provisional.
