# Session 01 approved product policies (not a frozen API)

**Owner authorization:** 2026-11-06, follow-up instruction "Do what you recommend, then proceed until the step you are supposed to." This approves precisely the earlier *recommended answer* in DEC-2026-11-06-01 and DEC-2026-11-06-02. It does **not** approve producer-owned JSON fields, tenant/auth permission details, conflict/reopen rules, migrations, runtime behavior, phase merge or production deployment.

## 1. Ownership: approved scope boundary

| Domain or operation | Owner | Binding boundary for PatchIt |
|---|---|---|
| Raw pentest capture and evidence log identities | PLogIt | Do not call its API/database or import it directly |
| Curated findings and original CVSS/severity / upstream SLA source | JudgeIt | Treat as immutable producer-owned data and preserve provenance |
| Durable tenant assets, remediation tickets and work history | PatchIt | PatchIt owns local state, server-side tenancy and audited transitions |
| Claimed fix, independent retest | PatchIt | Claim never constitutes verified remediation; verifier must independently approve under later policy |
| Audited risk exception | PatchIt | Time-limited acceptance is not a resolution or evidence erasure |
| Posture-metrics aggregation file | PatchIt | One-way output only; field contract and denominator remain open |
| Leadership dashboards | GaugeIt | Not implemented in PatchIt |

Scope acceptance is not an import/export schema approval. No JudgeIt finding JSON is defined or redefined here.

## 2. Asset identity and cardinality: approved core policy

- Asset primary identity is a PatchIt-owned **opaque UUID** unique within a tenant, independent of IP, hostname, DNS name, engagement, scanner target and source finding.
- Assets are never automatically joined based solely on recycled IP, matching hostname or other ambiguous discovery hints. Authorized explicit review and audit are required to resolve ambiguity.
- One durable PatchIt ticket is associated with each approved **tenant + producer namespace + source finding ID + durable asset ID** combination. The ticket has its own independent identity; do not substitute or overwrite upstream IDs.
- Identical repeat imports must preserve ticket identity and avoid creating duplicate tickets or side effects. Enforce this server-side using durable uniqueness/transactionality when a backend is built, including concurrent requests.
- Different tenant scopes cannot merge or expose each other's assets or tickets. Imported CVSS/severity, finding/log identifiers and source SLA provenance remain unchanged.
- A finding on two separately approved tenant assets leads to two independent remediation tickets, not one combined ticket. A single asset may have multiple findings over time.

These statements express **approved business semantics**, not an approved database key layout, data types for JudgeIt fields, role grants, JSON Schema or HTTP interface.

## 3. Unapproved gates, explicitly excluded from this authorization

1. **External JudgeIt producer-owned contract:** The live `Edison3060/JudgeIt` main tree, checked on 2026-11-06, has 59 entries and only planning/scaffolding. Its STEP-REGISTER has no started JRs and no approved remediation-tasks schema/producer fixture. PatchIt must not invent the producer format.
2. **Local typed/API contract:** Need signed fields, UUID claims, nullability, error envelopes, audit requirements, roles/tenant auth, importer trust and mapping authority before freeze (JR-002/JR-007).
3. **Source conflict/revision policy:** New finding revisions, changed scores/SLA, recurrence/reopen, merges/splits of durable assets and deletion/retention remain unapproved; no silent overwrite.
4. **Execution:** No backend/frontend/migration/CI exists in PatchIt; no compiled or HTTP integration acceptance can be claimed for JR-003–JR-005/JR-008–JR-010.
5. **Deployment and merge:** No approval to deploy; Session 01 remains bound to JR-001–JR-010. No Phase 01 merge without all 20 JRs and required gates.

## 4. Policy-only examples (NOT executed application tests)

- Finding F1 mapped by an authorized reviewer to UUID assets A1 and A2 in tenant T1 -> two distinct durable tickets; same input again -> same tickets, no duplicates.
- Same host/IP string for two different assets or tenants -> do not merge; require authorized review; deny cross-tenant access server-side.
- Marked "fixed" with no independent retest -> not resolved. Signed risk acceptance -> separate exception, not resolution.
- A proposed patch to an imported score or direct PLogIt API read -> unauthorized, no mutation.

F1/A1/A2/T1 are notation, **not** upstream JSON properties or real producer fixtures.

## 5. Reversion and next eligible work

Revert the documentation-only approval commit to undo the specification update; there are no database rows or application changes to roll back. Next safe work is to obtain a **real JudgeIt producer contract** and owner-approved tenant role rules, then draft local typed schemas with valid/invalid fixtures for review. Build/runtime acceptance belongs to later code JRs after prerequisites. Do not start JR-011 in this Session 01 follow-up.

## 2026-11-06 assumption-enabled development status

A local JDK21 `RemediationCore` and `patchit-provisional/0` JSON reader now exercise the approved policies with synthetic fixtures. The earlier inventory's absence-of-backend observation referred to the baseline before this development, and remains historically accurate; this module is not a running Spring Boot server. The user approved making provisional assumptions for other apps, **not** a final producer schema or a production security sign-off. See `docs/phase-01/LOCAL-CONTRACT-V0.md` and `TEST-EVIDENCE-V0.md` for implemented semantics and gaps.
