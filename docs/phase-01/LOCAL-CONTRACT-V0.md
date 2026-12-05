# JR-007 local cardinality interface, provisional v0

**Status: internally implemented and locally tested, pending external conformance and server integration.** This document freezes only PatchIt's own provisional v0 DTO/adapter surface, not a JudgeIt-owned export format. Owner authorized reasonable assumptions on 2026-11-06; replace this compatibility draft via explicit versioned adapter when the real producer contract exists.

## Local typed model and nullability

- `Actor(tenantId:UUID, userId:UUID, permissions:Set<Permission>)` is the **trusted application-side principal**; no actor fields are read from uploaded JSON. The backend authentication/session binding is future work, not implemented here.
- `Asset(tenantId:UUID, assetId:UUID, label:String)` has a tenant-scoped durable UUID generated in PatchIt. Labels, IP and hostnames never auto-join assets. Mapping is by approved asset ID.
- `Finding(tenantId, producerNamespace, sourceFindingId, sourceLogIds, severity, cvssScore)` preserves source identity, scores and log UUID provenance unchanged. `sourceLogIds` may be empty; `severity` and `cvssScore` are non-null; score is 0–10. No local CVSS rescoring method.
- `Batch(tenantId, exportId, sourceApp="JudgeIt", tasks:nonempty)` and `Task(finding, assetIds:nonempty)` are provisional DTOs. Top-level `contractVersion` must be exactly `patchit-provisional/0`. The JSON schema declares every field required and disallows unknown keys, including score rewrite requests.
- `ProvisionalJudgeItAdapter(expectedNamespace)` requires an application-configured namespace, independent of the uploaded `producerNamespace` claim. A file cannot choose a new trusted issuer namespace.
- `TicketKey(tenantId, producerNamespace, sourceFindingId, assetId)` is the durable association uniqueness key. `Ticket(ticketId:UUID, key, status=TRIAGE)` has a separate local ID. Repeated identical imports return the same ticket in the same running instance, with no duplicate audit events.
- An import preflights the whole batch before mutation. Unknown/cross-tenant assets, conflicting source scoring or provenance, duplicate ticket mappings, unexpected fields/versions and bad sourceApp are errors. Conflicting revisions are deliberately **rejected for review**, not silently overwritten; future governance may version this decision.

## Observed local tests versus pending integration

Execute `sh scripts/test_domain.sh` with Java 21 and Python jsonschema installed. Local synthetic suite: 1,045 assertions, including 40 parallel imports against one in-memory service, two assets for one finding, cross-tenant checks, 1,000 malformed JSON inputs and expected score/issuer denials. JSON Schema validates 1 positive/3 negative synthetic fixtures. These are **not** real JudgeIt exports, a Spring Boot HTTP API, PostgreSQL migration, multi-process uniqueness, persisted audit, browser verification or authenticated CSRF/session enforcement. Do not claim they are.

## Integration seam

The later Spring Boot controller/repository must construct `Actor` from server-side authentication, verify tenant, pin expected producer namespace/issuer, enforce rate/size limits and persist assets, findings, ticket keys and audit atomically using SQL constraints/transactions. JudgeIt's future producer schema must be adapted through an explicit compatible or new version, not by mutating producer identifiers or silently accepting extra fields. The planned GaugeIt export is outside Session 01.
