# PatchIt: outstanding owner approvals and engineering decisions

RES Suite - To Be Scoped and Planning Questions are not approvals. Keep owner-reserved decisions pending until an explicit answer.

### DEC-YYYY-NN | PENDING | JR-XXX | Decision title
- **Question requiring owner sign-off:**
- **RECOMMENDED ANSWER:** Specific best option FIRST.
- **Why:** Verified basis, risks and tradeoffs.
- **Alternative options / impacts:**
- **Blocked JR IDs:** Exact dependencies, while continuing safe independent work.
- **Owner answer/date:** Pending.
- **GitHub issue/commit/PR reference:**

### YYYY-MM-DD | Engineering choice | JR-XXX
- **Chosen routine solution / rationale:**
- **Alternatives rejected:**
- **Impact, tests and revert plan:**
- **GitHub commit:**

### DEC-2026-11-06-01 | PENDING | JR-002–JR-005 | Remediation ownership review and local interface
- **Question requiring owner sign-off:** Approve the proposed scope matrix in `docs/phase-01/OWNERSHIP-BOUNDARY-PROPOSAL.md` and authorize drafting an internal typed/API interface only after a confirmed JudgeIt producer schema, tenant policy and review?
- **RECOMMENDED ANSWER:** Approve the app ownership matrix **as a boundary only**, not an API/JSON field contract. Obtain the producer-owned contract and named reviewer acceptance before freezing fields or implementing services.
- **Why:** Master suite boundaries are stable but no producer fixture, backend, auth/tenant specification or implementation exists. Freezing field names now creates unreviewed contracts.
- **Alternative options / impacts:** Freeze speculative import JSON now (fast but incompatible with JudgeIt and unsafe); wait without capturing the boundary (less reviewable).
- **Blocked JR IDs:** JR-002, JR-003, JR-004, JR-005. JR-001 inventory is independent and complete.
- **Owner answer/date:** Pending.
- **GitHub issue/commit/PR reference:** `work/patchit-phase-01`; recorded in JR-002 checkpoint.

