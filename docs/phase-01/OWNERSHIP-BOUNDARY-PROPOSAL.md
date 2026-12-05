> **Decision update 2026-11-06:** Owner approved the ownership **boundary only** via DEC-2026-11-06-01. The original proposal below is historical. The binding subset is in [APPROVED-POLICY-BOUNDARIES.md](APPROVED-POLICY-BOUNDARIES.md); typed schema/API and producer fixtures are still **not frozen**.

# JR-002: remediation ownership boundary proposal

**NOT FROZEN. OWNER / REVIEWER SIGN-OFF REQUIRED (DEC-2026-11-06-01).** This document does not define a producer-owned JSON schema or authorize database/API implementation.

## Proposed responsibility matrix for review

| Operation or data | Owner | PatchIt action |
|---|---|---|
| Capture raw activity and log UUID | PLogIt | Do not import directly, query APIs, or write source data |
| Curate finding, CVSS vector/score, severity and source SLA | JudgeIt | Import as immutable upstream provenance; never rescore |
| Map a finding to an approved tenant asset | PatchIt | Link local durable asset to upstream reference only after tenant authorization and ambiguity checks |
| Create/update local remediation ticket, work history, assignment and clock state | PatchIt | Server-owned audited transactions; no client-only authorization |
| Engineer submits fix | PatchIt | Await independent verifier; do not resolve based on engineer claim |
| Verifier records retest outcome | PatchIt | Resolve only under approved verification policy; record evidence/audit |
| Authorized owner accepts bounded risk | PatchIt | Audited exception with expiry, not equivalent to resolved |
| Aggregate a period posture snapshot | PatchIt | One-way JSON output to GaugeIt after later export contract approval |
| Render leadership posture | GaugeIt | No PatchIt leadership dashboard business logic |

## Candidate *local* domain boundaries (not accepted typed API)

- `ImportedFindingReference`: preserves producer namespace, immutable source finding/log references, original severity/CVSS and source-declared SLA data (exact names/types require the JudgeIt producer contract).
- `TenantAsset`: PatchIt-controlled durable key, scoped to tenant; matching rules unresolved.
- `RemediationTicket`: PatchIt-owned identity and lifecycle separate from upstream IDs, references an asset and source finding.
- `RetestDecision` and `RiskException`: different local audited records; neither generated automatically from a fix claim.
- `PostureSnapshot`: future PatchIt-owned aggregate, not a direct ticket feed.

**Unresolved for any typed schema/API:** producer field names, JSON versions, nullability, source IDs, tenant and authorization claims, field limits, import behavior and error envelopes. JSON Schema Draft 2020-12 is a recommended validation dialect, not an adopted contract. Primary source: https://json-schema.org/draft/2020-12/ . Object-level authorization should be verified server-side: https://owasp.org/projects/api-security-project/ .

## Scenario fixtures for future implementation (DESIGN ONLY; NOT EXECUTED)

- **Positive O-1:** authenticated tenant A importer submits approved JudgeIt fixture with source finding UUID and scored properties. Expected: PatchIt retains source references unchanged, permits only local remediation fields, and reports no rescored values.
- **Positive O-2:** authorized verifier records an independent retest. Expected: only the approved verified result can resolve; fix submission alone remains awaiting retest.
- **Negative O-3:** importer or engineer proposes a CVSS rewrite. Expected: explicit authorization/immutable-field error and no changed finding score.
- **Negative O-4:** request attempts direct PLogIt data access. Expected: no such integration/endpoint and no side effects.
- **Negative O-5:** user in tenant B requests tenant A ticket. Expected: server denial, no response data or audit leakage.

No actual HTTP, database, browser, negative or race result exists; these are planned checks, not test fixtures certified against a real producer. Reviewer must approve contract and actual valid/invalid JSON examples before JR-002 can become DONE. A `schemaVersion` name is merely a *candidate* until JudgeIt approves its own format.
