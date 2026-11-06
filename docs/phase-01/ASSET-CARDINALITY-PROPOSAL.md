> **Decision update 2026-11-06:** Owner approved the **core identity and cardinality policy** via DEC-2026-11-06-02. The original proposal below is historical. See [APPROVED-POLICY-BOUNDARIES.md](APPROVED-POLICY-BOUNDARIES.md). Recurrence, source revisions, tenant roles and the field-level schema remain **unapproved**.

# JR-006/007: asset identity and ticket cardinality decision packet

**PROPOSED ONLY. NOT APPROVED, NOT A JSON SCHEMA OR DATABASE MIGRATION.** Approval required: DEC-2026-11-06-02. JudgeIt producer-owned fields and actual assets/tenant policy are unverified.

## Verified inputs and gaps

`Suite - Master Spec.md` §§8,12–13 requires continuously owned assets and source UUID propagation. `Suite - To Be Scoped.md` §§2.2,3,5 explicitly leaves asset/finding identity and the upstream schema undecided. `PatchIt - Planning Questions.md` has no signed answer. The phase source requires a two-asset worked example and negative tenant/ambiguous-host tests. The tracked GitHub tree has no backend, migration, auth/tenant implementation, approved JudgeIt JSON Schema, import fixture, actual asset inventory, or acceptance record. There is no safely executable endpoint for this work.

## Recommended policy for owner approval (not yet binding)

- Assign each tenant asset a durable opaque PatchIt-owned identifier, disjoint from current hostname and IP. A discovery label or host evidence is not a primary key.
- Treat the upstream reference as `tenant + producer namespace + source finding ID` (conceptual components, not final JSON names). Preserve source log IDs and scoring verbatim.
- For an approved mapping, recommend one stable PatchIt remediation ticket for each **source finding × tenant asset** association. Persist a separate ticket ID and apply server-side unique constraints; multiple import cycles must not blindly duplicate tickets.
- If asset evidence is ambiguous, do not silently auto-merge. Require authorized explicit resolution with audit record. Tenant boundaries override matching hints, even for equal source finding strings, hostnames or IPs.
- Reopening, new source revisions, merged assets, deleted assets, split tickets, and multi-tenant client representation are **not yet decided**; do not implement default behavior.
- Owner must also sign importer identity/trust, mapping authority, retention and tenant permissions, plus confirm schema compatibility with JudgeIt.

## Synthetic example scenarios, future tests (not executed)

| Fixture | Input/condition | Recommended expected behavior, pending approval |
|---|---|---|
| C-1 positive | Tenant A, JudgeIt finding F1, explicitly approved durable assets A1 and A2 | Two separately identified tickets, one (F1,A1), one (F1,A2); each retains same upstream F1 provenance |
| C-2 idempotent | Re-import exactly the same F1 + A1/A2 mapping | No new tickets or duplicate side effects; same local ticket identities |
| C-3 ambiguous | hostname `srv01` now maps to two candidate durable assets | Defer to review, not silent merge or automatic ticket mutation |
| C-4 recycled IP | Tenant A asset A3 now uses previous A1 IP | No identity merge based only on IP |
| C-5 tenant isolation | Tenant B has same hostname/IP/source finding string as Tenant A | Tenant B cannot read/write Tenant A assets/tickets; independent identity namespace |
| C-6 concurrency | Two concurrent same-finding same-asset imports | Atomic uniqueness/idempotency only; no duplicate tickets |
| C-7 provenance | Reimport attempts altered upstream finding UUID or severity | Error or explicit version-conflict handling; never rewrite original imported provenance without approved revision rules |

Example labels A1/F1 are **scenario identifiers**, not UUID format requirements or producer fixture fields. All expected behavior remains proposed. No application HTTP, transaction, audit, browser, race or CI tests have been run, and no golden fixture can be certified until policy and the producer contract are approved.

## Owner decision requested

**Recommended:** approve tenant-scoped opaque UUID identity, manual ambiguity handling and one ticket per source finding × approved asset; keep import revisions/reopen behavior pending explicit follow-up. Alternative single-ticket-per-finding sacrifices per-asset tracking; alternative host/IP identity risks false merging. Required next evidence: signed decision, JudgeIt producer contract and valid/invalid fixtures, typed local schema review, then implementation after foundation/auth is available.

**Rollback:** proposal and decision-record text can be reverted without DB or runtime effects.
