# PatchIt: self-contained latest JR/session handoff

| Field | Verified latest state |
|---|---|
| Session / scope | 01, Phase 01A, JR-001–JR-010 ONLY |
| Branch | `work/patchit-phase-01`, last JR follow-up checkpoint `09b12b8b7830dc055f20d4d42b2e1601ca3692a5`; reconciliation commit later (verify live branch head) |
| Main baseline | `7720806e3384574f07ae3713f75220aa4183b90e` |
| DONE | JR-001 and JR-006, repository requirements inventories ONLY |
| BLOCKED | JR-002, JR-003, JR-004, JR-005, JR-007, JR-008, JR-009, JR-010 |
| Last attempted step | JR-010 failure/race reassessment; BLOCKED, no runnable backend |
| Owner-approved | DEC-2026-11-06-01 ownership scope boundary ONLY; DEC-2026-11-06-02 opaque tenant asset UUID + finding×asset cardinality, ambiguity review and duplicate prevention ONLY |
| Owner-pending | DEC-2026-11-06-03 roles/tenant/mapping authority and local field review; DEC-2026-11-06-04 conflicting source revision/reopen/asset merge policy |
| Producer dependency | JudgeIt owns `remediation-tasks.json`; no producer-approved schema or real fixture on its main or Phase 01 branch |
| Contracts changed | No signed JSON Schema/API, source fields, migration, backend or frontend; only approved policy documentation |
| Test evidence | GitHub tree, branch, compare, register and log assertions; NO application Maven/DB/HTTP/browser/negative/race tests and no CI reported |
| PR / merge | None; phase has additional JR-011–JR-020 under Session 02, not started |
| Production | No deployment; no permission |
| Next exact safe task | Obtain approved JudgeIt schema+fixtures and signed tenant-role/revision decisions, then resume blocked JR-002/JR-007 contract freezing in Session 01 before implementing |
| Session boundary | **STOP after JR-010; JR-011 NOT STARTED.** Explicit new SESSION_NUMBER and owner sign-off required |

## What changed and why

Follow-up owner instruction on 2026-11-06 approved only previously recommended business policies. See `docs/phase-01/APPROVED-POLICY-BOUNDARIES.md`. Two already-completed inventories remain DONE. Each of eight blocked JRs was reassessed in order with a pushed docs checkpoint and dated log entry; no status inflated. Exact check commands, commit SHAs and test limitations are in `docs/phase-01/SESSION-01-REVIEW.md`. JudgeIt was read only; no other repos altered.

## Guardrails

Preserve finding/log UUIDs and source scores, shared-nothing DB, offline one-way JSON, tenant authorization and independent retest. Reject ambiguity, recycled IP auto-merge, cross-tenant access and silent source revisions when an implementation exists. Risk accepted is not resolved. Owner policy alone does not constitute typed or runtime acceptance.

## Restart

Read AGENTS.md, planning/README.md, every permanent docs/junior-execution record, mirrored Master Prompt and Rules to Follow, suite/app specs, exact Phase 01 and actual GitHub tree/branch/PR/tests. Do not trust historical README scaffold claims. To resume this scope, start from blocked JR-002 with verified dependencies; do not skip or enter Session 02 inadvertently.

## Master Prompt sign-off (not asserted complete)

- [ ] Changes and engineering approach understood.
- [ ] Inputs/errors/server-side permission enforcement tested (BLOCKED: runtime absent).
- [ ] No secrets or unapproved schema, no unsupported success claims.
- [ ] Primary evidence and actual vs. expected test results reviewed.
- [ ] Per-JR register, append-only log and handoff accepted and pushed.
- [ ] Owner explicitly authorizes next numbered session.

**Phase: Handoff. STOP after Session 01.**
