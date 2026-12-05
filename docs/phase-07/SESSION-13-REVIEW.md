# Session 13 review

**READY WITH PROVISIONAL INTEGRATION** for separately initiated Session 14, JR-131–JR-140, on `work/patchit-phase-07`. Phase 07 is stacked on unmerged Phase 06 at `c748bacba5b3329337579d05964a18ca3bafc2a6`.

| JR | Status | Evidence |
|---|---|---|
| JR-121 | DONE | Inventoried the V4 journal, reviewed ticket binding and missing signed producer contract. |
| JR-122 | IN REVIEW | Draft 2020-12 validated the provisional v1 input and refused a timestamp without a timezone. |
| JR-123 | IN REVIEW | V13 persists source SLA provenance. The tenant-scoped reader uses the exact reviewed ticket binding and a default-disabled switch. |
| JR-124 | IN REVIEW | Spring/PostgreSQL preserved exact source fields and the server receipt across replay. React rendered the matching UTC and localized deadline. |
| JR-125 | IN REVIEW | Missing timezone, changed payload, edited deadline and cross-tenant access were rejected without unauthorized mutation. |
| JR-126 | DONE | Inventoried the prior clock behavior, ticket revision rules and outstanding governance requirements. |
| JR-127 | IN REVIEW | Defined typed state and a versioned offline calendar fixture contract. |
| JR-128 | IN REVIEW | The isolated clock uses server time, explicit calendars and immutable transitions. |
| JR-129 | IN REVIEW | Fake-clock tests verified weekends, holidays, daylight saving, early resume and reopening. |
| JR-130 | IN REVIEW | Fixed errors preserve accrual on duplicate pause, negative state, backwards time, and expired, future or wrong-version permits. |

## Verification

- OpenJDK 21.0.13.1 compiled the full main and test trees with `javac -proc:none -parameters -encoding UTF-8 -source 21 -target 21 -cp <resolved jars> -d <classes> @<source list>`. JUnit Console 6.0.3 ran `execute --class-path <classes, dependencies and application resources> --scan-class-path=<classes> --details=summary` from the backend directory with the two guarded local database URLs. All 32 passed, including six clock cases, exit 0. Spring Boot 4.1.2 on PostgreSQL 16.16 applied Flyway 12.4.0 migrations V1–V13. The existing HTTP ticket GET returned 200, and an authenticated CSRF-backed deadline edit returned 403. Journal row counts, provenance and creation audit were checked after rejection.
- A separate disposable PostgreSQL 16.16 database was migrated to V12, seeded with a v0 journal row, then migrated to V13. Flyway `migrate()` applied one forward migration and `validate()` succeeded, exit 0. SQL confirmed the original finding ID, digest, deadline and received timestamp survived and both new source metadata fields remained null.
- `npm --prefix frontend test` passed 25/25. `npm --prefix frontend run build` and `npm --prefix frontend run lint` exited 0. The presentation test verified the UTC and en-GB / Asia-Bangkok dates and the unknown deadline with React server rendering.
- `python scripts/check_session13_contracts.py` passed four fixture outcomes. The Session 11 checker and eleven inherited local Java, JSON and static smoke commands passed on their final run. The Session 05 HTTPS script exited 2 at its guard because the required local HTTPS fixture was unavailable.
- Early Maven attempts used a runtime-only Java installation and failed compiler setup after dependencies resolved. The direct OpenJDK compiler and console tests above supplied the successful evidence. Initial PostgreSQL Unix sockets were denied, so final runs used a disposable TCP-only loopback cluster. The first full-suite run reported 31/32 because the inherited migration-version assertion still expected V12. The updated exact expectation includes V13. The first offline service smoke could not compile an added logging dependency, and replacing that logger with the Java logging API restored all 30 service and 20 JDBC construction checks. The integration test confirmed the fixed debug message still reached Spring's captured log.

## Pending acceptance

Phase 06 acceptance, signed JudgeIt schema and tenant binding, an approved SLA calendar and pause/reopen authority, ticket revision participation and durable clock history remain open. DEC-03, DEC-04 and DEC-05, CI and independent security review remain pending, along with earlier artifact-storage, broader writer authorization, browser/TLS and applied V2 checksum gates.

The recommendation is to keep the reader default-disabled and the calculator isolated until the owner approves the source binding and operator privileges. A production clock must persist state transitions and enforce tenant access before using them for escalation or posture reporting. The frontend presentation is exercised with a synthetic fixture and has no production route. GaugeIt contract behavior remains unchanged. Phase 07 is for stacked draft review. Apply a reviewed forward migration if an environment has already applied V13.
