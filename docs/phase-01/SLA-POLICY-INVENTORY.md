# JR-011: SLA and verification inputs inventory (2026-11-06)

## Verified source
- `planning/RES-application-plan/PatchIt Workspace/Project Info/PatchIt - Product Spec.md`: PatchIt owns operational SLA tracking and retest, JudgeIt provides source deadline/severity. A claimed fix is not a verified close; risk acceptance is separate.
- `planning/RES-application-plan/Suite - Handoff Contracts and Evidence.md`: draft 2026-11-02 proposes source policy version and UTC due timestamp; expressly says JudgeIt→PatchIt schema is not designed.
- `docs/phase-01/APPROVED-POLICY-BOUNDARIES.md`: preserve upstream provenance, tenant-scope asset/finding keys and no hidden source re-scoring.
- `docs/junior-execution/DECISIONS.md`: DEC-03 role grants and DEC-04 revision handling are still pending approval for production.
- Actual phase-branch `RemediationCore.java` is JDK21 in-memory. No approved governance register, Spring server, database migration, source SLA fixture, tenant auth backend or signed reviewer-approved role matrix.

## Recommended provisional policy
Use immutable dueAt and policy version inherited from a replaceable offline JudgeIt adapter, UTC instants; null dueAt yields UNKNOWN rather than fabricated deadline. Unsupported pausing/reopening fails closed pending signed policy. Remediation claimant cannot independently verify. Audit and expire risk acceptance separately from resolution. No production claim.

## Acceptance and rollback
Inventory complete, not freeze/production authorization. Test evidence: GitHub `fetch_file` successful for above spec and code, 404 for phase branch INTEGRATION-ASSUMPTIONS before recovery from main, no Maven/HTTP/database test. Revert only this JR-labeled phase-branch docs checkpoint; no data touched. Next JR-012 provisional versioned schema/fixtures.