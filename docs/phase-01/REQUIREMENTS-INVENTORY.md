# Phase 01A: evidence inventory (JR-001 and JR-006)

**Status:** Verified repository inventory; not product-approval evidence. **Baseline:** main commit `7720806e3384574f07ae3713f75220aa4183b90e`, tree `c7bffe33762f7a2d278656a2181329a5410b9fb4`, inspected 2026-11-06.

## Executed repository checks

| Check | Expected | Actual |
|---|---|---|
| GitHub GET `/repos/Edison3060/PatchIt/git/trees/main?recursive=1` | Actual tracked files | Success, 58 tree entries, not truncated |
| GitHub GET `/repos/Edison3060/PatchIt/contents/backend?ref=main` | Backend presence test | 404 NOT_FOUND: no backend directory |
| GitHub GET `/repos/Edison3060/PatchIt/contents/.github?ref=main` | CI presence test | 404 NOT_FOUND: no CI directory |
| GitHub GET `/repos/Edison3060/PatchIt/pulls?state=all&per_page=100` | Prior work/PR check | Success, empty list |
| `docs/junior-execution/STEP-REGISTER.md` on main | Actual JR completion | JR-001–JR-010 all NOT STARTED |
| Tree paths for `frontend/`, `tests/`, `backend/`, migrations and schema fixtures | Implementation prerequisites | Absent |

The tracked root consists of `.gitignore`, `AGENTS.md`, `Caddyfile`, `README.md`, two Compose YAML files, `docs/`, and the mirrored `planning/` tree. No Java/React service, migration, application test, schema fixture or workflow is present. Historic scaffold claims in the archived July documentation are not live files.

## Authority and dependency inventory

| Concept | Responsible app | Locked boundary / unresolved implementation |
|---|---|---|
| Raw capture, source log UUID | PLogIt | PatchIt must not directly access PLogIt or its DB |
| Formal finding, CVSS/severity, remediation guidance and upstream SLA policy | JudgeIt | The producer-owned `remediation-tasks.json` schema and real fixture are not available |
| Durable tenant asset, ticket lifecycle, workflow assignment, work log, verification record and audited risk exception | PatchIt | Asset identity/cardinality, tenant roles and acceptance policy require approval |
| Aggregated posture metrics | PatchIt produces; GaugeIt consumes | `posture-metrics.json` schema is not approved; not part of this session |
| Heatmaps, leadership dashboards and compliance presentation | GaugeIt | Not a PatchIt feature |

Verified sources: `Suite - Master Spec.md` §§3–13, `PatchIt - Product Spec.md` §§2–8, `Suite - To Be Scoped.md` §§2–5, `Suite - Handoff Contracts and Evidence.md`, `PatchIt - Planning Questions.md`, Phase 01 source, and `docs/junior-execution/DECISIONS.md`. The suite handoff research explicitly labels JudgeIt-to-PatchIt as not designed. Neither a field-by-field producer schema nor producer fixture was found in the tracked repository. No owner decisions were recorded.

## Required decisions and ownership

- **DEC-2026-11-06-01:** Owner/reviewer signs the remediation scope matrix and grants authority to freeze the local ownership interface. Proposed matrix is in `OWNERSHIP-BOUNDARY-PROPOSAL.md`; this is not approval.
- **DEC-2026-11-06-02:** Owner approves durable tenant asset identity, matching/disambiguation and finding × asset ticket cardinality. Proposed options and scenarios are in `ASSET-CARDINALITY-PROPOSAL.md`.
- **External dependency:** JudgeIt producer must supply an approved `remediation-tasks.json` schema and at least one real conformance fixture; PatchIt must not manufacture that upstream contract. Tenant roles/authorization and privacy retention remain future approval gates.
- **Change owner:** PatchIt Builder Lead documents inventory and gate state; product owner approves product policy; JudgeIt contract owner approves producer fields.
- **Rollback:** Revert only the Phase 01A documentation commits on the phase branch. No migrations, secrets, production data or runtime configurations changed.
- **Verification limit:** GitHub content/tree reads are factual inventory tests, not HTTP application tests. `mvn test`, frontend build, database assertions, audit checks and concurrent-import tests are **not run** because there is no implementation.


## JR-006 asset/ticket cardinality inventory (2026-11-06)

- Inputs reviewed: `Suite - To Be Scoped.md`, `PatchIt - Planning Questions.md`, `PatchIt - Product Spec.md`, `Suite - Master Spec.md`, `Suite - Handoff Contracts and Evidence.md`, and original Phase 01 JR-006–JR-010. No approved identity or cardinality answer was found.
- Missing prerequisite files: backend entity/repository/migration/auth code, actual JudgeIt producer-owned schema and conformance fixtures, owned asset inventory and mapping authority policy. No local runnable service/test fixture exists.
- Ownership: PatchIt owns tenant asset IDs and remediation ticket identities, JudgeIt owns source finding IDs and scores, owner decides cardinality, JudgeIt producer approves export shape.
- Decision packet: `ASSET-CARDINALITY-PROPOSAL.md`; approval pending DEC-2026-11-06-02.
- Evidence command: GitHub GET `/git/trees/main?recursive=1` successful, 58 tree entries, no backend/frontend/migration/schema paths. GitHub GET `/contents/backend?ref=main` 404. Expected absence/presence check matched the actual scaffold. No app test command exists; no CLI exit code or HTTP application assertion.
- Rollback: revert Phase 01A docs; no data migration or active ticket mutation.
