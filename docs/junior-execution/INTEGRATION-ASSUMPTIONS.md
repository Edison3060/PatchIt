# PatchIt: provisional cross-application integration ledger

This is the persistent reconciliation backlog for **JudgeIt task import and PatchIt → GaugeIt metrics export**. The owner authorizes implementation using reasoned provisional assumptions while other apps are unfinished. **No entries are confirmed until the real producer and consumer are tested together.** Provisional contracts are not approval to rewrite producer-owned semantics or break deployed behavior.

After every JR involving another app, append/update the relevant entry and reference its ID from `STEP-LOG.md` and `SESSION-HANDOFF.md`. Carry the unverified integration obligation into the final session readiness verdict. A synthetic passing fixture is real evidence for *local fixture behavior only*, never for external interoperability.

## Entry template

### INT-001 | PROVISIONAL | JR-XXX | Interface or behavior

- **Scope:** JudgeIt task import and PatchIt → GaugeIt metrics export
- **Producer / consumer:** JudgeIt → GaugeIt
- **Current ground truth:** Repo, file paths, commit SHAs and JSON examples actually inspected; state what is verified and what is inferred
- **Recommended assumption chosen:** Explain the interim behavior and why it is reasonable
- **Assumed contract:** Version, schema path, fields, identifiers, units, null/error behavior, UTC rules and ownership
- **Replaceable integration boundary:** Adapter/validator module and tests; never direct shared database writes
- **Fixture paths:** Synthetic producer/consumer input and expected output with reproducible commands
- **Actual local test outcome:** Command, environment, exit code, expected versus observed
- **Real producer/consumer verification:** PENDING until tested with real output; link evidence when eventually confirmed
- **Reconciliation task:** Specific future adaptation and owners, applicable JR IDs or GitHub issue
- **Status:** PROVISIONAL / CONFIRMED / SUPERSEDED, never implicitly upgraded
- **References:** STEP-LOG JR, decision ID, commit SHA and PR

## Existing provisional entries

_None recorded yet. Creation of this ledger does not mean any JR was attempted._

### INT-001 | PROVISIONAL | Session 01 / JR-002–JR-010 | JudgeIt import local adapter
- **Ground truth:** `ProvisionalJudgeItAdapter.java`, `contracts/patchit-provisional-judgeit-v0.schema.json`, Session 01 synthetic fixtures in phase branch; suite handoff research explicitly says JudgeIt producer output has no approved schema.
- **Assumption:** `patchit-provisional/0` is only a *PatchIt-local* strict file adapter for tenant, issuer, upstream finding/log UUID, score, and approved asset UUID mapping.
- **Boundary/tests:** JDK-only in-memory `RemediationCore` and fixture contract checks. Session 01 log reported 1,047 checks; not rerun in this session and not proof of producer integration.
- **Reconciliation:** Compare real JudgeIt remediation-tasks.json when available; verify real producer export, tenant grants, privacy and source timestamps, adapter version migration. Owner: JudgeIt exporter and PatchIt importer. **Real validation PENDING.**

### INT-002 | PROVISIONAL | JR-011–JR-015 | JudgeIt source SLA into PatchIt policy
- **Verified evidence:** PatchIt Product Spec says SLA and severity are JudgeIt-owned; Suite Handoff Contracts research (draft 2026-11-02) lists a proposed due timestamp and SLA version, not producer output. No approved governance register or real JudgeIt schema found.
- **Assumed `patchit-sla/0`:** tenantId, ticketId, sourceFindingId, sourceLogIds (immutable UUIDs), slaPolicyVersion, ingestedAt UTC, dueAt UTC or null. Unknown due is UNKNOWN; no computed severity-derived deadline. Local state includes claimant-independent verifier proof and expiring approved exception.
- **Replaceable boundary:** JDK21 `SlaVerificationPolicy.java`, `contracts/patchit-provisional-sla-v0.schema.json`, `contracts/fixtures/session-02/`. No HTTP, database sharing or direct JudgeIt runtime calls.
- **Testing:** Local synthetic positive/negative/unit and schema checks, not yet producer conformance.
- **Reconciliation:** JudgeIt provides actual policy/SLA schema, source revisions and timezone source; owners agree pause/reopen clock, business calendar, tenant actor grants, retest evidence and risk expiry; rerun cross-product importer and persistence tests. **Real validation PENDING.**

### INT-003 | PROVISIONAL | JR-016–JR-020 | PatchIt posture metrics file to GaugeIt
- **Verified evidence:** Suite handoff draft lists desired counts, windows/denominator/MTTR and marks Handoff 3 not designed; GaugeIt actual consumer compatibility not confirmed.
- **Assumed `patchit-posture/0`:** producer PatchIt, tenant and snapshot UUID, UTC windowStart/windowEnd/dataCutoff, assetPopulation denominator, aggregate ticket/asset/SLA/retest/exception/severity counts and mean verified-remediation seconds; completeness explicitly `PROVISIONAL_UNVERIFIED`.
- **Boundary:** JDK21 `PostureMetricsAdapter.java` and `contracts/patchit-posture-v0.schema.json`, generated single offline JSON; no cross-application DB/API or exposed source identifiers.
- **Fixture/test:** `contracts/fixtures/session-02/valid-posture.json`, expected-invalid fixtures and `scripts/test_session02.sh`; synthetic local behavior only.
- **Reconciliation:** Verify metrics period and snapshot deduplication, denominator source, severity and MTTR method, metadata/provenance and privacy with real GaugeIt consumer; finalize v1 field names and compatibility migration. **Real validation PENDING.**

### 2026-11-06 | Session 02 JR-016 source inventory update (INT-001/INT-003)
- Direct GitHub REST GET default-branch root contents for Edison3060/JudgeIt and Edison3060/GaugeIt on 2026-11-06: only README, AGENTS, docker compose, Caddyfile, docs, planning, gitignore. No backend or schemas in either root. This *does not* prove all possible branches lack work, but provides no real export/import conformance proof.
- Real producer/consumer fixture validation remains PENDING for both ends. Local Java schema tests are synthetic and independent. Reconcile owner-approved contracts at JR-061 onward and JR-181 onward; do not claim verified interop.

### 2026-11-06 | Session 02 JR-020 final provisional integration and reconciliation evidence
- **Source/fixture/test linkage:** Exact Git blob SHA for tested SlaVerificationPolicy: `d2586e38b2cff4834630d98c343d15288f06fe6d`; PostureMetricsAdapter: `b7d0c3d69fb221e659a6e8b1a81b5646f44758c3`; Session02ContractTest: `5673dac2b823adc46376c6cd6a5b48fa9c9765ee`. Corresponding files staged in phase branch JR-013/JR-018/JR-019.
- **Real local testing on 2026-11-06:** OpenJDK 21.0.12.1; Python jsonschema 4.26.0. `sh scripts/test_session02.sh` exit 0, 48 Java assertions (including 40 same-JVM synchronized reimport calls), 2 Draft2020-12 schemas and 7 fixtures, generated output validated against posture schema without mutating fixtures. 2 positive accepted, 5 negative rejected. Separate happy/negative Java tests 5/6 checks exit 0.
- **Still NOT verified:** JudgeIt producer schema or handoff, GaugeIt consumer import, multi-tenant Spring Security server/CSRF/SQL transactional constraints, real SLA policy and risk approval, retention/manifest, CI scanners or PR review. Do not label actual interoperability successful. INT-001/002/003 remain provisional. New foundational Session 03 can proceed independently; reconcile phase-01 branch when gate passes.

### 2026-11-06 | INT-002 JR-020 temporal correction and policy approval requirement
- Synthetic local actor policy now caps risk exception at **90 days** pending explicit risk-owner signoff (DEC-07). Dates earlier than approval do not count as accepted, and expired waivers never become verified fixes. Do not interpret this cap as the JudgeIt source SLA, enterprise-approved risk framework or production policy.
- A repeated fix claim clears failed retest evidence; a snapshot assessed before later verification cannot look forward. Local JDK21 52 assertions pass. Reconcile with real ticket row security, audit immutability, retest evidence validation and risk approval delegation before phase merge. **INT-002 remains PROVISIONAL.**

### 2026-11-06 | INT-003 JR-020 temporal aggregation correction (PROVISIONAL)
- **Verified local behavior:** `PostureMetricsAdapter.TicketMeasure` now requires an explicit `stateObservedAt` and a complete `riskAcceptedAt`/`riskAcceptedUntil` pair. A row with state observed after `sourceDataCutoff` is rejected rather than inventing its historical status. Risk exceptions are counted only when `riskAcceptedAt <= sourceDataCutoff < riskAcceptedUntil`. Import and source IDs stay tenant-scoped; export contains aggregates only.
- **Tests:** OpenJDK21 `sh scripts/test_session02.sh` exit 0: 55 assertions, including post-cutoff risk not retroactive, future state rejection and incomplete waiver interval rejection; seven synthetic JSON fixtures expected ACCEPT/REJECT; generated JSON schema PASS.
- **Remaining external debt:** Actual source event history with a tenant-scoped audit/replay query is necessary to certify true historical state; `stateObservedAt` is only a local adapter assertion, not persisted proof. Verify the denominator, approval provenance, cutoff semantics and report replay with GaugeIt and real SQL, including immutable event evidence, before marking INT-003 CONFIRMED.
- **Owner / status:** PatchIt exporter and GaugeIt consumer later; PROVISIONAL (no real interoperability). DEC-08, STEP-LOG JR-020 follow-up, draft PR #1.

### INT-004 | PROVISIONAL | Session 03 JR-026–JR-030 | Local source-to-database mapping
- **Evidence 2026-11-07:** PatchIt Phase01 `RemediationCore` + `ProvisionalJudgeItAdapter`, `patchit-provisional/0` draft and original Phase02 roadmap. No approved JudgeIt producer export and no accepted tenant role schema. Phase01 PR #1 still draft.
- **Assumption / ownership:** PatchIt owns `patchit.tenants`, `assets`, `tickets`, `import_batches` with `tenant_id`, immutable `source_issuer/source_finding_id/source_export_id` and independent ticket/asset UUIDs. JSON seed fixture `patchit-foundation/0` is synthetic only; not an authorized JudgeIt contract. No online integration or database sharing.
- **Replaceable boundary:** `contracts/patchit-foundation-row-v0.schema.json` and Flyway `backend/src/main/resources/db/migration/V1__foundation.sql`. Assumed issuer string and UUID/owner identity are not producer-approved; future DTO mapping must adapt without changing accepted persisted source IDs.
- **Tests/reconciliation:** Local JDK/schema/static checks only, actual PostgreSQL16/Flyway startup, negative FK/UNIQUE, persisted batch rerun, tenant auth, reviewer signoff and genuine JudgeIt producer sample PENDING (JR-034/035, JR-061 onward). Do not upgrade status to CONFIRMED. Owner PatchIt importer and JudgeIt exporter. Sources: Phase02 original requirements and existing Phase01 INT-001.

### 2026-11-07 | INT-004 provenance refinement (PROVISIONAL)
- Session03 JR-030 review found that tenant+batch FK alone could attach a ticket with the wrong issuer to a batch. Added composite (tenant,batch,issuer) FK and a seventh guarded negative fixture; test guard now requires literal `patchit_test_` DB name prefix. Local `sh scripts/test_phase02_offline.sh` exit0 proves only JSON/JDK/static checks; real PostgreSQL rejection and authentic JudgeIt source issuer are **PENDING**. See Phase02 draft PR #2 and JR-030 review checkpoint `f367691f92b02c3f01c58dec73cccc8bf6e06a5e`.

### INT-005 | PROVISIONAL | Session04 JR-032–JR-035 | DTO mapping to JudgeIt source and PatchIt-owned state
- **Grounded evidence:** Phase01 `ProvisionalJudgeItAdapter` and `RemediationCore`, Phase02 Flyway V1 and Phase02 original roadmap, as read on 2026-11-08. Actual JudgeIt schema and role policy still unapproved; Phase01/02 PRs #1/#2 draft.
- **Assumption / version:** PatchIt-only `patchit-domain/0` synthetic envelope (schema `contracts/patchit-domain-dto-v0.schema.json`). It carries tenantId, assetId, ownerPrincipalId, ticketId, importBatchId, sourceIssuer, sourceFindingId, sourceExportId and verification/SLA/posture snapshot UUIDs. All UUID strings RFC format, UTC instants, null `dueAt` only for unknown upstream deadline. No source IDs rewritten, no shared DB; explicit tenant equality and relational references fail closed in `DomainDtoEnvelope`.
- **Boundary / fixtures / tests:** `web/dto/DomainDtoEnvelope.java`, strict JSON schema and session04 synthetic accept/reject fixtures; JDK21 constructor tests 15 checks and jsonschema4.26.0 3 local fixture outcomes, exit0. These do not prove Jackson wire roundtrip, real owner FK, authenticated tenant SQL or producer/consumer compatibility.
- **Reconciliation:** JudgeIt exporter and PatchIt importer must agree true version/ID issuer and tenant identity before live import; PatchIt DB owners supply tenant-scoped repository and audit/verification/SLA state persistence in later roadmap. INT-001/004 remain PROVISIONAL, no real interoperability. Owner PatchIt + JudgeIt; status PROVISIONAL.

### 2026-11-08 | Session04 JR-040 handoff | INT-005 still PROVISIONAL
- Session04 authored strict `patchit-domain/0` DTO and Java records preserving source UUID independent of ticket UUID and enforcing same-tenant references. Actual JDK21 15 assertions, synthetic Draft2020-12 3 fixtures and Node22 health 4 tests pass; source/test Git blobs compared locally. This proves only local shapes/constructor/client logic, not actual JudgeIt producer or GaugeIt consumer, Jackson runtime, persisted PostgreSQL constraints or tenant authorization.
- **Real verification still PENDING:** source issuer/owner/tenant approvals, real upstream payload and consumer format, authenticated DTO mappings, independent retest evidence and historic posture data persistence. Owners JudgeIt exporter, PatchIt importer/services and GaugeIt receiver, reconcile in later relevant JRs and before accepted Phase02 merge. No DB shared, no one-way JSON version promoted. References DEC-11/12/13, draft Phase02 PR #2 and Session04 JR logs.

### INT-006 | PROVISIONAL | Session05 JR-042–JR-050 | Tenant authorization for offline one-way JSON handoffs
- **Verified sources:** PatchIt Phase02 Flyway V1/DTO source at 0863e280 and Session05 Spring auth drafts; DEC-03 remains PENDING. JudgeIt/GaugeIt genuine producer/consumer auth mapping not reviewed; old INT-001–005 remain PROVISIONAL.
- **Assumed boundary:** PatchIt-only patchit-session/0 and patchit-tenant-query/0 synthetic *internal* fixtures bind server session tenantId/principalId/role. No changes to JudgeIt remediation-tasks.json or GaugeIt posture-metrics.json, no shared database, issuer/source IDs immutable.
- **Fields/version/ownership:** tenantId and principalId UUID from trusted PatchIt DB; five provisional role enum strings; active membership required per operation, role grants NOT signed. Null/unknown roles rejected, untrusted JSON identity never authorizes a request. No UTC import/export clock or source version changed.
- **Fixtures/tests:** contracts/fixtures/session-05 valid and invalid session/query fixtures (two pairs), schema validation Python3 jsonschema4.26.0 expected accept/reject exit0. Actual authenticated SQL, role revocation, cross-tenant IDOR, JudgeIt import and GaugeIt consumer integration NOT RUN.
- **Reconciliation:** PatchIt security/product owner signs DEC-03 permission matrix, roles for import/export/verification/risk, HTTP+PostgreSQL authority and privacy tests; reconcile with JudgeIt source tenant grants (JR-061 onward) and GaugeIt metrics authorization (JR-181 onward). Keep local adapters replaceable and IN REVIEW until authentic producer/consumer tests. Owner PatchIt security + JudgeIt importer + GaugeIt consumer. Status PROVISIONAL. Reference Session05 JR logs and draft Phase03 stacked PR.

### 2026-11-11 | Session06 JR-052–JR-060 reconciliation: INT-001–006 remain PROVISIONAL
- **Verified in PatchIt only:** New `patchit-audit/0` internal schema synthetic valid/invalid, backend session CSRF/limit/audit and React session parser/proxy. Java21 39 isolated checks (19 budget, 12 stubbed audit, 8 negative), Node22 20 synthetic/static test cases and Python jsonschema four fixture outcomes passed locally. No versioned JudgeIt→PatchIt/GaugeIt integration boundary changed, no shared DB, no producer/consumer field promoted. `patchit-session/0` remains a PatchIt-only session projection; JWT/role identities are not received from JudgeIt.
- **Unverified external:** JudgeIt issuer/membership mapping, actual producer JSON, GaugeIt posture file acceptance, signed DEC-03 tenant/import/export/retetst/risk grants, real Postgres FKs/CSRF/IDOR/server session and authenticated browser. All stay pending and original relevant JRs IN REVIEW. Owner PatchIt security, JudgeIt exporter and GaugeIt consumer. Source docs/phase-03/SESSION-06-REVIEW.md and JR052–060 logs; next reconciliation Phase04 import JR061 onward and posture export Phase10 JR181 onward.

### INT-007 | PROVISIONAL | Session07 JR-061–JR-065 | Strict JudgeIt remediation tasks import
- **Ground truth (2026-11-11):** PatchIt `ProvisionalJudgeItAdapter.java` and `contracts/patchit-provisional-judgeit-v0.schema.json` only cover `patchit-provisional/0`; no actual signed JudgeIt output. Read-only JudgeIt Phase04 `contracts/` has decision-register, provisional API and PLogIt legacy schemas, not approved remediation-tasks export. Phase04 original JR-061–070 wording requires source finding/log identity, assetRef, CVSS vector, dueAt.
- **Assumption:** PatchIt-owned offline file `patchit-judgeit/0` with `schemaVersion`, `sourceApp=JudgeIt`, `producerNamespace`, `tenantId`, `exportId` UUID, `tasks` (1..1000). Each task requires `sourceFindingId`, ordered distinct `sourceLogIds` (max100), opaque `assetRef` (no auto-match), exact CVSS 3.1 vector, `cvssScore` 0..10, severity and `dueAt` strict UTC Z seconds or null. Producer controls score/deadline; imported tenant/issuer never grant authority.
- **Boundary/tests:** `contracts/remediation-tasks.schema.json` + `contracts/fixtures/session-07/`; local Python3 jsonschema4.26.0 1 accept/5 reject exit0 after corrected initial UUID pattern. Future `ingest/TaskParser` and journal do not share JudgeIt's DB or perform network sync.
- **Real interoperability:** PENDING producer-generated signed export, matching signature/namespace/tenant authority, CVSS version and assetRef approval; future JudgeIt exporter + PatchIt importer reconcile before JR-064 DONE or phase merge. DEC-03 roles unapproved; INT-001–006 remain PROVISIONAL. Reference Session07 JR-061/062 log. Status PROVISIONAL.

### 2026-11-11T20:26:21.900Z | INT-007 refinement JR-067 | PROVISIONAL internal import journal
- **Known PatchIt evidence:** V1 import_batches unique (tenant, issuer, exportId); no approved upstream JudgeIt signed format; synthetic TaskParser works. **Assumed** internal patchit-import-journal/0 fields tenantId, sourceIssuer, exportId, importBatchId, status PENDING_ASSET_REVIEW, stagedRecordCount, replayed. Full raw immutable JSON, SHA256 and source finding/log refs stored only in PatchIt DB; no downstream API data or shared DB. Valid+invalid fixtures in contracts/fixtures/session-07, Python jsonschema4.26.0 2 expected outcomes/4 assertions exit0.
- **Unverified:** authentic source signature, producer schema/issuer/tenant grants, import policy DEC-03, real Postgres V4 and transactional rollback. JudgeIt exporter + PatchIt security/DB owner to reconcile before JR067/068 acceptance and Phase04 merge. Remain PROVISIONAL, no integration claim.

### INT-008 | PROVISIONAL | Session07 JR-066–JR-070 | PatchIt-only atomic offline source candidate journal
- **Actual sources:** PatchIt Phase04 TaskParser, V1 import_batches unique source key, new V4 source_import_payloads/source_import_records and internal TaskImportService; JudgeIt approved signed remediation-tasks producer file NOT found. Schema versions patchit-judgeit/0 input, patchit-import-journal/0 internal result, provenance tenantId/sourceIssuer/exportId/sourceFindingId/sourceLogIds/opaque assetRef/CVSS3.1/dueAt. No shared database, no cross-app API, no ticket creation, no source IDs rewritten.
- **Assumptions:** Caller supplies verified tenant and trusted issuer out-of-band; internal import flag remains OFF before signed role policy DEC-03. V4 transaction/append-only behavior is designed but not yet proven against PostgreSQL16/Flyway; identical exact source bytes dedupe under tenant+issuer+export, changed same key conflict. Status PENDING_ASSET_REVIEW does not indicate remediation.
- **Evidence:** OpenJDK21 parser34, synthetic service30 and stubbed JDBC SQL20 assertions exit0; Draft2020-12 synthetic valid/13 invalid producer outcomes and 1 valid/1 invalid result, Python19 SQL/source static markers exit0. Guarded PostgreSQL negative fixture not run (psql unavailable), full Spring AOP/transaction/CI/security/real signature NOT verified. JR070 fixes nonfinal proxy, checks physical candidate count on replay.
- **Reconciliation:** JudgeIt exporter/security and PatchIt import authority approve signed schema, tenant+issuer trust, CVSS variant, assetRef, source-log privacy and grants; PatchIt DB owner must verify prior V2 Flyway history, migrate disposable PostgreSQL16 V1–V4, run actual concurrent two-file import and failed-record rollback/no-partial tickets and DB audit; review source retention and safety. Carry to JR071–080 and Phase04 PR, never mark CONFIRMED on synthetic tests.

### INT-009 | PROVISIONAL | Session 08 asset matching and import review
PatchIt-local patchit-import-preview/0 uses the Session 07 synthetic JudgeIt envelope, exact trusted tenant and issuer asset bindings, and read-only outcome counts and provenance IDs. It has no external consumer or database writes. JudgeIt exporter and PatchIt security/data owners must reconcile signed format, mapping authority, source-log visibility and audit before enabling an upload or review API. See JR-072 and JR-077 and their fixtures. Pending DEC-03 and V2 history continue to gate runtime verification.

### INT-009 verification update | JR-080
The internal preview and React fixtures passed locally. Real Spring/PostgreSQL on a newly migrated isolated database confirmed transaction proxy, replay, evidence ID preservation and rollback using the synthetic source fixture. An unauthenticated upload returned HTTP 401 and did not mutate the DB. Provisional status remains for genuine JudgeIt data and authorization, persisted mapping and operator audit, authenticated browser and prior V2 checksums.

### INT-010 | PROVISIONAL | Session 09 asset identity and team ownership
PatchIt-local patchit-asset-identity/0 and patchit-asset-ownership/0 use separately supplied opaque inventory keys and tenant-scoped UUIDs. PatchIt owns the local asset/team data. No JudgeIt assetRef is interpreted as a PatchIt key or alias, and no source IDs, producer schema, or GaugeIt export fields change. The direct schema path on JudgeIt main and work/judgeit-phase-04 returned 404. Replace the inventory authority handoff when approved and verify explicit persisted binding against signed files with JudgeIt and PatchIt data/security owners. Session 09 JSON fixtures and native persistence tests are local only. See JR-082–JR-090.

### INT-010 verification update | JR-090
Native disposable PostgreSQL 16.16 and real Spring transactions verified local asset identity, team history, denied scope and rollback. Existing import regression retained source IDs and created zero tickets. The tested ticket transfer fixture preserves the original ticket; signed reassignment rules, source-attested inventory, trusted binding, and authentic JudgeIt/GaugeIt interoperability remain unverified.

### INT-011 | PROVISIONAL | JR-091–JR-095 | Exact JudgeIt revision binding

GitHub returned 404 for the expected `contracts/remediation-tasks.schema.json` on JudgeIt `main` and `work/judgeit-phase-04`. PatchIt uses the existing V4 synthetic journal and defines local `patchit-asset-finding/0` readback. An explicit tenant reviewer links an opaque durable asset to one exact immutable batch and finding/reference row. Issuer, export, hash and ordered log UUIDs come from the journal. JSON fixtures are local only. Python Draft 2020-12 accepted the valid association and rejected empty evidence. JudgeIt exporter and PatchIt importer must verify signed real export identifiers, revision lineage, and source-binding authority before production use. DEC-03 and DEC-04 remain open.

### 2026-11-23 | INT-011 evidence update | JR-094–JR-100

Local Spring/PostgreSQL tests verified two distinct associations with ordered evidence, exact replay, conflicting references and tenant isolation. A retirement leaves original source rows, alias, tickets, and due timestamps available for history. The V4 adapter permits an empty sourceLogIds array. Malformed UUIDs remain invalid. Real JudgeIt conformance, revision reconciliation and approved binding authority remain pending. The tests do not validate a live SLA engine or an approved transfer. See Phase 05B review and the per-JR log.


### INT-012 | PROVISIONAL | JR-102 | Ticket creation from a reviewed local binding\nPatchIt consumes its own V7 link and V4 journal record. The internal patchit-ticket-creation/0 receipt is local, with tenant, asset, ticket, issuer, batch, finding, asset reference, assignee, state, and creation/replay outcome. Draft 2020-12 accepted the synthetic valid receipt and rejected null assignee. No GaugeIt projection changes. The expected JudgeIt schema path on main and Phase 04 returned 404. The JudgeIt exporter and PatchIt reviewer must reconcile signed issuer, tenant and exact revision authority under DEC-03/04 before enabling this path.


### 2026-11-24 | INT-012 evidence update | JR-104–JR-110\nNative PostgreSQL 16.16, Flyway V1–V10 and Spring transactions verified internal creation, stable replay, source identity, exact binding, ordered evidence, assignee-only work transitions and audit rollback. Loopback authentication and ticket GET validated the existing read projection. The test uses a local synthetic JudgeIt envelope. Signed source lineage, approved role and revision policies, external inventory authority and genuine interoperability remain pending with PatchIt and JudgeIt owners. No GaugeIt contract changed.

### INT-013 | PROVISIONAL | JR-112 and JR-117 | Local ticket work contracts

The activity and revision command versions are PatchIt-local and use the existing synthetic reviewed binding. Neither changes JudgeIt IDs, imported due dates, or the GaugeIt aggregation contract. An activity description carries no upstream or managed file identity. JudgeIt exporter and PatchIt security owner still need to verify signed import binding, and PatchIt product/security owners must approve storage retention, role grants, and any later exposure. Phase 07 must reconcile active clock mutation with revision semantics. See the Phase 06 contracts and Session 12 logs for local fixture and runtime evidence.

### 2026-11-25 · JR-122 · PROVISIONAL

INT-014. PatchIt-local patchit-judgeit/1 adds policyVersion and sourceEventAt to the existing offline envelope. importedAt is server-owned journal receipt time. A null dueAt represents unknown. Source repository inspection found no authoritative producer contract. JudgeIt exporter and PatchIt security/data owners must reconcile signed schema, tenant binding, timestamps and policy IDs before enabling real intake.

### 2026-11-25 · JR-127 · PROVISIONAL

INT-015. patchit-sla-clock-policy/0 is PatchIt-local. The source deadline and JudgeIt policy version remain untouched; neither JudgeIt nor GaugeIt consumes this calculator state. Review accrual and calendar semantics with PatchIt owners and reconcile later GaugeIt methodology before any operational export.

### INT-016 · PROVISIONAL · JR-132

patchit-sla-escalation-policy/0 is a PatchIt-local fixture. It uses the existing exact source deadline binding and a synthetic tenant and route key. JudgeIt does not supply these routing rules. GaugeIt has no consumer for outbox data. PatchIt product/security and provider owners must approve policy and reconcile effective calendar and idempotency before operational activation.

### INT-017 · PROVISIONAL · JR-137

patchit-sla-history/0 projects one tenant ticket's recorded evidence locally. It preserves the exact stored source deadline and distinguishes recorded time from the logical source-deadline boundary, active/pause intervals and terminal outcomes. The timeline is neither a JudgeIt envelope nor a GaugeIt export. Reconcile effective deadline, reopen cycles, source revisions, retest/outcome authority and period methodology with PatchIt product/security and GaugeIt owners before integration.

### INT-016 and INT-017 · Session 14 verification

Spring/PostgreSQL V1–V15 and synthetic JudgeIt ingestion verified local outbox deduplication, bounded simulated outcomes, exact provenance, immutable timeline cutoffs and tenant denial. Sender/recipient policy, approved clock/source revision semantics, signed JudgeIt verification and genuine GaugeIt interoperability remain pending. Neither services nor fixtures create a new live cross-application link.

### INT-018 · PROVISIONAL · JR-142–JR-150

PatchIt-local patchit-retest-request/0 and patchit-independent-verification/0 reuse the existing exact tenant ticket binding. Commands carry opaque evidence tokens, and verdicts use the provisional patchit-retest-policy/0 identifier. V16–V17 store local events and leave offline cross-app schemas and source JudgeIt identifiers as they were. JudgeIt Phase 08's OfflineAppHandoff returns curated bytes and does not establish a signed producer schema or evidence binding. The expected schema path returned 404 on JudgeIt main and Phase 08. PostgreSQL and Draft 2020-12 checks use synthetic evidence. PatchIt product/security owners must approve DEC-03, method, evidence custody and retention. PatchIt and JudgeIt owners must reconcile the authentic signed source binding, and GaugeIt and PatchIt owners must attest how durable verified resolutions count without conflating them with failed retests or risk acceptance.

### INT-SESSION16-A | PROVISIONAL | JR-151–JR-155 | JudgeIt replay and local recurrence
- JudgeIt Phase 09 OfflineAppHandoff.java blob 032024d1de3f075f8f26cad67775b084a7ee6094 stages selected opaque JSON bytes. The reviewed source supplies no recurrence contract or trusted mapping. Keep recurrence exclusively local through patchit-ticket-recurrence/0 and leave the importer independent. Local fixtures are under fixtures/session16.
- Reconcile signed tenant binding, source revision identity and recur-versus-new rules with JudgeIt and DEC-04. Run a real producer replay before external acceptance. Carry recurrence reporting into GaugeIt aggregation review.

### INT-SESSION16-B | PROVISIONAL | JR-156–JR-160 | Risk exceptions and future GaugeIt aggregation
- PatchIt Product Spec and Suite Handoff Contracts describe time-bound exceptions and separate historical posture measures. The local patchit-risk-acceptance/0 contract keeps risk exceptions separate from ticket resolution and SLA. Classification applies to an open ticket's current revision and a trusted time strictly before expiry.
- Keep reason and actor details inside PatchIt. Reconcile time windows, renewal/expiry and resolution counting with the eventual GaugeIt implementation and DEC-03/07 before any aggregation or real consumer conformance claim. The command schema and fixtures exercise only local behavior.


### Session 17 · JR-162 · Board projection

The board is a PatchIt-local preview. It reads persisted tenant ticket state and does not add a JudgeIt or GaugeIt flow. Legacy RISK_ACCEPTED state and current expiring risk overlays are distinct. DEC-03 and signed provenance remain open.


### Session 17 · JR-167 · Ticket detail provenance

The preview reads the immutable issuer and finding/export UUIDs and only the exact matched source record for severity and SLA. The view and synthetic contracts are PatchIt-local. Signed JudgeIt tenant binding and operational evidence custody remain unresolved. No new file exchange occurs.

### 2026-11-27 · Session 18 asset and ticket projections

The new projections display the existing locally recorded external key, aliases, ownership history and original finding IDs. The recurrence indicator requires an existing PatchIt recurrence record. Synthetic tenant fixtures exercise the local projections and leave signed JudgeIt identity binding and authentic handoff validation open under the existing import entries. The offline JSON contracts and GaugeIt methodology receive no change in this session.

### INT-003 | 2026-11-28 | Provisional persisted posture cohort

PatchIt owns the internal patchit-posture-population/0 projection. It reads its own V1–V19 ledger. JudgeIt Phase 10 PR #10 contains draft judgeit-remediation/1 and a judgeit-remediation/0 compatibility projection. GaugeIt Phase 09 PR #8 reports rejection of unsigned PatchIt drafts. Those sources do not authorize identity, completeness, publication or methodology. Retain separate databases and offline export. Future acceptance requires signed producer evidence and matching GaugeIt ingest tests on the eventual exported bytes.

### INT-003 | 2026-11-28 | Session 19 local aggregation evidence

The separate patchit-posture-aggregation/0 projection adds internal wall-clock MTTR, observed SLA breaches, revision-scoped risk exceptions, reopen count and severity. Draft 2020-12 and local synthetic PostgreSQL fixtures passed. JUnit covered duplicate source keys, source cutoff, no mutation and verified closures. The existing patchit-posture/0 adapter remains available for its synthetic tests. Reconcile publication identity, stable snapshot provenance, signing and cohort comparability with GaugeIt in Session 20. No authentic cross-app acceptance claim.

### INT-003 | 2026-11-28 | Provisional offline export and GaugeIt reconciliation

PatchIt owns patchit-posture-export/0 under DEC-08. The local compatibility checker anticipates canonical content replay, exact trusted tenant UUID binding and overlapping-period quarantine. GaugeIt draft Phase 10 at 9d59029f1b69e69f8afcb7751e76e3a21a76641e uses a distinct synthetic dialect and raw-byte digest. Align both owners on actual signed files, crosswalk, authority, completeness, privacy, replay persistence and change control before interoperability acceptance. Keep the download default-disabled and the applications independent.


### 2026-11-29T02:09:01Z · JR-202

JudgeIt Phase 11 commit 04fc2f9509fc25591daebe900e8afc89021a4e46 provides a provisional judgeit-remediation/1 shape with CVSS 4.0 and finalized metadata. This checkpoint uses PatchIt's local patchit-judgeit/1 fixture. JudgeIt and PatchIt owners still need to reconcile the published version, signed recipient binding and semantic fields. A fixture check does not count as producer interoperability.

### Session 23 · INT-001/003 · Provisional source probes

JR-221–225 used JudgeIt's synthetic compatibility projection at `527ab4f839cda2a376d10d0777f7b6d9acb1fee2` for `patchit-judgeit/0`. PostgreSQL preserved source IDs and the second-precision deadline through explicit asset binding and durable ticket replay. Native `judgeit-remediation/1` was refused. Authentic signed JSON, version and SLA precision agreement, issuer and tenant binding, and fixture privacy remain open.

JR-226–230 used the generated monthly preview bytes and the GaugeIt parser at `2c46ab5cf37c485ede8c34b1bc814f1658fbab3e`. Its own synthetic control passed. The unsigned PatchIt preview returned `INVALID_FIELDS`. The local preview tested scope, counts, replay, overlap and incomplete cutoff. Signed export, method and freshness approval, tenant mapping and durable ingest remain open. See [Session 23 review](../phase-12/SESSION-23-REVIEW.md).


### 2026-12-01T06:12:33.282Z · JR-237

The handoff pins patchit-judgeit/0 and patchit-posture-export/0 as provisional interfaces. Signed issuer and recipient binding, freshness and GaugeIt acceptance remain open under INT-001 and INT-003.
