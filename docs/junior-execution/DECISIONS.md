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

### DEC-2026-11-06-01 | APPROVED (BOUNDARY ONLY) | JR-002–JR-005 | Remediation ownership review and local interface
- **Question requiring owner sign-off:** Approve the proposed scope matrix in `docs/phase-01/OWNERSHIP-BOUNDARY-PROPOSAL.md` and authorize drafting an internal typed/API interface only after a confirmed JudgeIt producer schema, tenant policy and review?
- **RECOMMENDED ANSWER:** Approve the app ownership matrix **as a boundary only**, not an API/JSON field contract. Obtain the producer-owned contract and named reviewer acceptance before freezing fields or implementing services.
- **Why:** Master suite boundaries are stable but no producer fixture, backend, auth/tenant specification or implementation exists. Freezing field names now creates unreviewed contracts.
- **Alternative options / impacts:** Freeze speculative import JSON now (fast but incompatible with JudgeIt and unsafe); wait without capturing the boundary (less reviewable).
- **Blocked JR IDs:** JR-002, JR-003, JR-004, JR-005. JR-001 inventory is independent and complete.
- **Owner answer/date:** 2026-11-06, user instructed to do the recommended option. Approved ownership matrix **only**; did not approve typed schema/API or tenant role details. Remaining external producer schema and reviewer approval are blocked.
- **GitHub issue/commit/PR reference:** `work/patchit-phase-01`, Session 01 approval and JR-002 reassessment.

### DEC-2026-11-06-02 | APPROVED (CORE POLICY ONLY) | JR-007–JR-010 | Durable asset identity and finding × asset ticket policy
- **Question requiring owner sign-off:** Approve the proposed tenant-scoped stable asset key, explicit matching and one-ticket-per-source-finding-per-approved-asset cardinality in `docs/phase-01/ASSET-CARDINALITY-PROPOSAL.md`, including recurrence/reimport behavior?
- **RECOMMENDED ANSWER:** Use an opaque PatchIt-owned durable asset UUID scoped to a tenant, never derive identity from IP/hostname; create one durable PatchIt ticket per approved asset and distinct namespaced JudgeIt finding, with a server-side uniqueness guard. Keep ambiguous mappings in explicit review, preserve original upstream references and never merge cross-tenant. Request separate approval on recurrence and imported revision handling.
- **Why:** A finding can affect multiple physical assets, while IPs and hostnames change/reuse. Stable internal IDs allow accountable work and idempotent imports without claiming equality from untrusted host strings.
- **Alternative options / impacts:** One ticket per finding loses per-asset accountability; ticket per observation duplicates work; hostname/IP keying silently merges unrelated assets; ticket per CVE collapses distinct findings.
- **Blocked JR IDs:** JR-007, JR-008, JR-009, JR-010. JR-006 inventory can complete without resolving the choice. Implementation additionally depends on an approved JudgeIt producer schema, tenant auth and backend skeleton.
- **Owner answer/date:** 2026-11-06, user instructed to do the recommended option. Approved tenant-scoped opaque asset UUID, explicit ambiguity review, one-ticket-per-namespaced-finding-and-approved-asset and no duplicate side effects. Did not approve recurrence, conflicting revisions, asset merge/split, role grants, producer JSON or field-level schema.
- **GitHub issue/commit/PR reference:** `work/patchit-phase-01`, Session 01 approval and JR-007 reassessment.
