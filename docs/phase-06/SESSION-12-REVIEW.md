# Session 12 review

**READY WITH PROVISIONAL INTEGRATION** for independently authorized Session 13, JR-121–JR-130. Phase 07 should stack on this unmerged Phase 06 branch. Phase 06 continues to target unmerged Phase 05 at `ca8280baac1b8f609fc16b7b2d96f2dd03c654bf`.

| JR | Status | Evidence |
|---|---|---|
| JR-111 | DONE | Source, requirements, owners and activity gaps inventoried. |
| JR-112 | IN REVIEW | Provisional activity schema accepts a note and a metadata declaration, and rejects an external file reference. |
| JR-113 | IN REVIEW | Default-disabled internal activity service and Flyway V11. An append links scoped metadata and its audit record in one transaction. |
| JR-114 | IN REVIEW | Spring and PostgreSQL verified ordered notes, a proposed fix and metadata, with correct actor and cursor. Existing HTTP ticket readback stayed at TRIAGE. |
| JR-115 | IN REVIEW | Invalid text and metadata, foreign and unassigned access, revoked membership, deletion and retirement guards verified. Activity failure rolled back the audit insert. |
| JR-116 | DONE | Current ticket mutators, audit structure and absent active SLA owner inventoried. |
| JR-117 | IN REVIEW | Revision command schema and provisional request replay contract validated. |
| JR-118 | IN REVIEW | Flyway V12 adds server-managed revisions and receipt uniqueness. Historical rows and source identifiers survive migration. |
| JR-119 | IN REVIEW | Concurrent requests from the assigned operator yielded one revision-1 receipt and one internal 409. The other tenant administrator was denied. |
| JR-120 | IN REVIEW | Concurrent duplicate replay and delayed retry returned the original receipt. Modified or stale requests conflicted. A failed audit rolled back state and revision and allowed a subsequent retry. |

## Executed checks

- OpenJDK 21.0.13 compiled the main and test Java trees with `javac -proc:none -parameters -encoding UTF-8 -cp <resolved dependencies> -d <classes> @<source list>`. JUnit Platform Console 6.0.3 ran `execute --scan-classpath=<classes>` with production resources on the classpath and two fresh local database URLs selected by `PATCHIT_TEST_DATABASE_URL` and `PATCHIT_ASSET_TEST_DATABASE_URL`. All 24 tests started and passed, exit 0. Both Spring Boot 4.1.2 contexts ran real PostgreSQL 16.16 and Flyway 12.4.0 with V1–V12. HTTP tests used loopback CSRF and login cookies, followed by scoped ticket GET. The 409 is verified at the internal service boundary.
- A separate Flyway database migrated to V10, received a legacy TRIAGE ticket with a source UUID and a state audit event, and then migrated through V12. Exit 0. Flyway validation passed. The legacy ticket retained its source UUID, the revision initialized at zero, and the existing event retained null operation fields. Native database checks also passed for activity foreign keys, append-only history, concurrent updates and duplicate-operation rollback.
- `npm --prefix frontend test` passed 24/24. Build and lint exited 0. The inherited domain, phase 02 and Session 02/04–08 smoke scripts exited 0. Session 11 JSON checks and both local Session 12 schemas passed, including three extra cases for multiline text, blank text and a trailing newline in a filename.
- Initial Maven repository resolution and scratch-only compiler/classpath setup attempts failed. The backend result above is from the final real JUnit Console run. These tests use disposable synthetic data.

## Phase 06 acceptance

PR #6 remains draft. Phase 05 acceptance, CI, independent security review, DEC-03 and DEC-04, signed JudgeIt revision and tenant binding, and historical V2 checksum verification are pending. Artifact storage and retention, authorization for two distinct writers, active SLA edits and browser/TLS acceptance remain pending. Current activity and transition writes stay internal and default-disabled. Attachments are metadata declarations. No storage action or application deployment occurred. GaugeIt receives no additional per-ticket data.

Apply a reviewed forward migration to change a database that has already applied V11 or V12. The draft branch history and prior migration contents are preserved.
