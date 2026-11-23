# Phase 05B assessment

Session 10 covers JR-091–JR-100 on `work/patchit-phase-05`. [Draft PR #5](https://github.com/Edison3060/PatchIt/pull/5) stacks on [draft PR #4](https://github.com/Edison3060/PatchIt/pull/4) at `d5fa3d83e98cf6ebbd70c5dd79063432621fa665`.

| JR | Status | Checkpoint |
|---|---|---|
| JR-091 | DONE | `564588d3776aba0debf53f3c188c0157e01ee700` |
| JR-092 | IN REVIEW | `fa372fa1e25e978ffc5eca82c24bf27b5b95529a` |
| JR-093 | IN REVIEW | `759d8854a0899ba122b4172df05aac54e84aefad` |
| JR-094 | IN REVIEW | `45f8157e59bca13c59e819bebeb836de2495a35f` |
| JR-095 | IN REVIEW | `ed7df20178e45f106ab0b8d650eb535c686033c4` |
| JR-096 | DONE | `9da8fa4ec58de4d0ae617795b3eb4c1b41f49222` |
| JR-097 | IN REVIEW | `918a10e385ff5599957e857fae8f4224ca3e7c9c` |
| JR-098 | IN REVIEW | `07beafc25256fc4c01b3813feb67fa7870968f39` |
| JR-099 | IN REVIEW | `459ddb5a3ac1d7563e7c7c3106fb8160a4a1c08a` |
| JR-100 | IN REVIEW | This commit |

V7 stores the explicit link to one immutable tenant journal row with original finding and evidence IDs, record hash, batch and reviewer. V8 adds append-only retirement without moving aliases, tickets or evidence. Retirement denies new asset associations. Exact repeats return the original receipt. The default-disabled internal feature uses existing current-membership checks. No new API or production role grant was introduced.

## Executed evidence

| Command | Expected and observed |
|---|---|
| `mvn -f backend/pom.xml -Dmaven.compiler.release= -Dmaven.compiler.source=21 -Dmaven.compiler.target=21 test` with both guarded test DB URLs and an ephemeral Maven proxy | Exit 0, 13/13 passed on OpenJDK 21.0.13, Maven 3.9.11, Spring Boot 4.1.2 and PostgreSQL 16.16. Fresh Flyway V1–V8. Two assets kept distinct ordered evidence for one finding, exact replay preserved the first reviewer, conflicting and cross-tenant requests failed, and retirement preserved open and resolved ticket and source history. Database guards blocked new links on retired assets, ticket reassignment and edits to history. The retirement/link race completed with one valid ordering. |
| `npm --prefix frontend test`, `npm --prefix frontend run build`, `npm --prefix frontend run lint` | All exit 0, 24/24 on Node 24.22.3. The first attempt encountered an incomplete dependency installation. |
| `sh scripts/test_domain.sh` | Exit 0, 1,047 existing domain and 55 policy/handoff assertions and their archived fixtures. Added the already-required TaskParser to the compiler inputs and corrected the test's multiline duplicate asset list rewrite. |
| `sh scripts/test_session07_parser.sh`, `sh scripts/test_session07_service.sh`, `sh scripts/test_session08.sh` | Exit 0, 34 parser, 30 service, 20 JDBC construction, 16 mapping and 16 preview checks. |
| Python Draft 2020-12 with FormatChecker | Exit 0, association and retirement samples each accepted a valid sample and rejected the invalid sample. The provisional association contract permits an empty evidence list where the producer adapter does. |

Intermediate Maven dependency resolution initially failed through a stale sandbox proxy. Direct JUnit Console verified interim checkpoints. The final Maven run used the current proxy and both guarded synthetic databases. Local Java source/target 21 flags were needed because the installed Java runtime lacks the compiler release metadata.

## Phase gate and handoff

Across Phase 05, four inventories are DONE and sixteen JRs remain IN REVIEW. Local tests verify the prototype behaviors. Phase 04 and Phase 05 remain draft. Signed JudgeIt output and binding, DEC-03 role grants, DEC-04 merge/replacement and revisions, external inventory authority, ticket reassignment, live SLA transfer checks, authenticated/browser acceptance, V2 applied checksum history, mandatory CI and independent security review remain pending. A synthetic imported due date does not validate an active SLA engine.

READY WITH PROVISIONAL INTEGRATION for separately authorized Session 11 JR-101–JR-110. Begin with ticket identity inventory and stack `work/patchit-phase-06` on unmerged `work/patchit-phase-05` after reviewing the controller. Phase 05 acceptance and production release remain pending. Revert source commits from the unmerged branch if needed and use forward migrations on any applied database.
