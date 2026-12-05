# Session 17 review

Phase 09 stacks on unmerged Phase 08 at `c441d591182be3b2620265f608df90389b41018f`. [Draft PR #9](https://github.com/Edison3060/PatchIt/pull/9)

| JR | Status | Evidence |
|---|---|---|
| JR-161 | DONE | Catalogued the board placeholder, scoped ticket reads, revisioned workflow and missing owners. |
| JR-162 | IN REVIEW | Defined a bounded tenant snapshot and a versioned start command with fixtures. |
| JR-163 | IN REVIEW | Added the opt-in board and keyboard-operable Start work action under the existing assignee policy. |
| JR-164 | IN REVIEW | One authorized transition and one audit receipt persisted across exact replay and Chromium reload. |
| JR-165 | IN REVIEW | Wrong actor, foreign tenant, missing CSRF, malformed input, stale revision and network interruption behaved safely. |
| JR-166 | DONE | Catalogued source binding, imported SLA, activity, audit and independent verdict ownership. |
| JR-167 | IN REVIEW | Defined a scoped detail and cursor contract with valid and invalid fixtures. |
| JR-168 | IN REVIEW | Added a read-only source and audit view for the active assigned administrator. |
| JR-169 | IN REVIEW | Exact provenance, independent verification and 105 events across two pages were read without changing evidence. |
| JR-170 | IN REVIEW | Revoked role, wrong actor, foreign ticket/cursor, missing attachment and malformed Markdown passed local checks. |

## Reproduction

- OpenJDK 21.0.13.1, Spring Boot 4.1.2, PostgreSQL 16.16 and Flyway V1–V19. The existing disposable loopback database guards were active. ECJ 3.42.0 compiled with `-21 -g -proc:none -parameters -encoding UTF-8`. JUnit Console 6.0.3 `execute --class-path <classes,resources,POM dependency classpath> --scan-class-path=<classes> --details summary` passed 58/58 with exit 0 and zero skips. Four Chromium 158.0.8127.0 scenarios passed via `frontend/tests/browser/session17.mjs`. The JUnit browser selectors use `PATCHIT_TEST_CHROMIUM` and `PATCHIT_TEST_PLAYWRIGHT` with a disposable backend and a loopback Vite proxy. The test sources used separate loopback addresses to exercise the production rate limiter without cross-scenario interference.
- Maven 3.9.11 `mvn -Dmaven.compiler.release= -Dmaven.compiler.source=21 -Dmaven.compiler.target=21 test` passed 58/58 with exit 0 and zero skips. The installed Java runtime lacks the release API signatures required by unmodified `mvn test`. The first source/target retry reported all assertions passing but failed at Surefire transport because Chromium inherited native stdout. Capturing browser subprocess output through a temporary file fixed that run. No POM, compiler, or CI configuration was changed.
- On Node 24.22.3 and Vite 7.1.12, `npm test` passed 29/29, and `npm run build` and `npm run lint` exited 0. The new Node checks exercise all four Session 17 fixtures and request validation.
- The five Session 11, 13, 14, 15 and 16 contract scripts and eleven inherited smoke scripts exited 0. The Java smoke wrapper used the Java 21 compiler module with source and target 21.
- Spring Security's [CSRF reference](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html), checked November 27, 2026, informed reuse of the existing session token for the POST. Real Spring confirmed missing CSRF returns 403. The preview handler returns the correct empty status for stale writes and denied detail reads.

## Release gates and handoff

The ticket preview defaults to disabled. The start action also requires the existing internal workflow switch. The detail preview requires active administrator assignment and keeps evidence locators and risk reasons private. The board caps the first snapshot at 100 rows. Session 18 owns asset views, filtering and broader browser accessibility. Imported SLA is displayed as a source deadline while authoritative clock rules remain open.

Draft PRs 1–9 remain unmerged. DEC-03/04/07, signed JudgeIt tenant binding, managed attachment custody and retention, the legacy retest transition, SLA outcome authority and routing, GaugeIt aggregation, applied V2 checksums, production TLS, required CI and independent security review remain open. The preview uses no migrations or external handoff changes. A Git revert rolls back the draft changes.

Readiness is READY WITH PROVISIONAL INTEGRATION once the controller saves Session 18, JR-171–JR-180, on the same branch.
