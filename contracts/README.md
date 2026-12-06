# Resolve provisional offline Rescore adapter contract

This is **Resolve-owned compatibility draft v0**, not a real Rescore producer contract. The owner authorized independent reasonable upstream assumptions on 2026-11-06. Reconcile this version with Rescore's real producer-owned export before claiming interoperability. Unknown versions must be rejected.

Direction: Rescore -> offline JSON -> Resolve. No live cross-app API; direct Research input rejected. Source finding/log identifiers, severity and scores are immutable. Asset UUIDs are Resolve-owned and must be approved within a tenant. The file's sourceApp and tenantId are untrusted claims, not authentication. A future authenticated importer must check a server-side actor, issuer trust, file size, tenant, audit, and mapped asset authorization.

Assumed v0 root fields: contractVersion, sourceApp, tenantId, exportId and tasks. Each task: producerNamespace, sourceFindingId, sourceLogIds, severity, cvssScore and assetIds. These are local field names only, not a Rescore API promise. UUIDs in fixtures are synthetic; no real producer fixture has been run.

Validation: `python3 scripts/check_contract_fixtures.py` uses Python jsonschema Draft202012Validator; Java 21 core: `sh scripts/test_domain.sh`. No Maven, HTTP, PostgreSQL persistence, multi-instance uniqueness, security integration, production deploy or real upstream conformance is built or verified. Version/revision reconciliation is a future explicit task; do not silently change scores/IDs.
