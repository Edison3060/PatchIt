# PatchIt provisional offline JudgeIt adapter contract

This is **PatchIt-owned compatibility draft v0**, not a real JudgeIt producer contract. The owner authorized independent reasonable upstream assumptions on 2026-11-06. Reconcile this version with JudgeIt's real producer-owned export before claiming interoperability. Unknown versions must be rejected.

Direction: JudgeIt -> offline JSON -> PatchIt. No live cross-app API; direct PLogIt input rejected. Source finding/log identifiers, severity and scores are immutable. Asset UUIDs are PatchIt-owned and must be approved within a tenant. The file's sourceApp and tenantId are untrusted claims, not authentication. A future authenticated importer must check a server-side actor, issuer trust, file size, tenant, audit, and mapped asset authorization.

Assumed v0 root fields: contractVersion, sourceApp, tenantId, exportId and tasks. Each task: producerNamespace, sourceFindingId, sourceLogIds, severity, cvssScore and assetIds. These are local field names only, not a JudgeIt API promise. UUIDs in fixtures are synthetic; no real producer fixture has been run.

Validation: `python3 scripts/check_contract_fixtures.py` uses Python jsonschema Draft202012Validator; Java 21 core: `sh scripts/test_domain.sh`. No Maven, HTTP, PostgreSQL persistence, multi-instance uniqueness, security integration, production deploy or real upstream conformance is built or verified. Version/revision reconciliation is a future explicit task; do not silently change scores/IDs.
