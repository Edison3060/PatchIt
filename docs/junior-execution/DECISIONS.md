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

### DEC-2026-11-06-03 | PENDING | JR-002, JR-003, JR-007, JR-008 | Tenant roles, mapping authority and interface review
- **Question requiring owner sign-off:** Which authenticated tenant-scoped roles may import a producer file, approve ambiguous asset matches, edit a ticket, independently verify retests, accept expiring risk and export metrics? Who is the reviewer for typed local/API fields?
- **RECOMMENDED ANSWER:** Deny by default; require explicit tenant membership and separate least-privilege grants for import/mapping, remediation work, independent verification, risk-exception approval and export. Server-side authorization and audit must not derive from a UI-only role or untrusted JSON tenant field.
- **Why:** The approved asset policy says tenant isolation and manual review, but without a signed permission matrix no service can safely identify an authorized mapper or verifier.
- **Alternative options / impacts:** One tenant-wide superuser role (fewer roles but poor separation of duties and risk approvals); autonomous matching without approval (silent false merges).
- **Blocked JR IDs:** JR-002–JR-005 and JR-007–JR-010 where tenancy/authorization applies. Obtain signed details before implementing endpoints; do not infer authority from this recommendation.
- **Owner answer/date:** Pending; 2026-11-06 approval covered core policy, not tenant grants.
- **GitHub issue/commit/PR reference:** `work/patchit-phase-01` Session 01 continuation.

### DEC-2026-11-06-04 | PENDING | JR-007–JR-010 | Revisions, recurrence, asset merges and import conflict outcomes
- **Question requiring owner sign-off:** How do revised JudgeIt findings/SLA/CVSS and repeated imports affect existing tickets, and how are asset merges/splits or recurrent findings represented without losing audit history?
- **RECOMMENDED ANSWER:** Keep original source references immutable; quarantine conflicting imports and ambiguous remaps for reviewed handling, record separate provenance/audit events, and never silently close, rescore, overwrite or delete an existing ticket. Define approved version and reopening semantics in a later typed contract.
- **Why:** Deterministic ticket identity is agreed, but distinct revisions and recurrence can be mistaken for duplicates or falsely resolved conditions.
- **Alternative options / impacts:** Automatically overwrite the old record (loses provenance and may corrupt SLA); create a new ticket per import (duplicate work and inflated posture metrics).
- **Blocked JR IDs:** JR-007–JR-010 and future importer/retest work relying on conflict behavior.
- **Owner answer/date:** Pending; not included in the approval of core cardinality policy.
- **GitHub issue/commit/PR reference:** `work/patchit-phase-01` Session 01 continuation.

### 2026-11-06 | Engineering choice | JR-002–JR-010 | Assumed JudgeIt consumer contract v0 for independent development
- **Chosen routine solution / rationale:** Owner authorized plausible other-app assumptions. PatchIt defines `patchit-provisional/0` as a **local consumer adapter**, not producer-approved `remediation-tasks.json`; strict field set, one-way offline JSON, immutable source IDs and scores, issuer-configured namespace and tenant-scoped domain service. Conflicting same-source changes fail closed pending reviewed resolution. Domain implementation uses in-memory Java21 core until Phase 02/03 Boot+PostgreSQL+auth.
- **Alternatives rejected:** Invent a canonical JudgeIt producer format, call JudgeIt API live, merge hostnames/IPs automatically, accept forged issuer/tenant, or claim DB/HTTP tests from in-memory assertions.
- **Impact, tests and revert plan:** Local fixture/schema test 1 valid and 3 negative, Java 21 1,047 assertions across two-asset/reimport/tenant/provenance/40 concurrent same-JVM calls and malformed JSON. No producer conformance, persistence, multi-instance concurrency or Spring authorization. Revert only phase-branch commits, no production data.
- **Remaining decisions:** DEC-2026-11-06-03/04 affect later production integration, **not blocking** provisional Session 01 domain work; they are not falsely marked approved.
- **GitHub commit:** `work/patchit-phase-01` JR-010 final checkpoint; inspect live tip SHA.

### 2026-11-06 | Scope interpretation | DEC-2026-11-06-03/04
- **Interim status:** These approvals remain PENDING **for eventual production integration**, not blocked prerequisites for the provisional synthetic v0 Java domain module authorized by the owner. The provisional permission set is minimal `ASSET_MAP`, `TASK_IMPORT`, `TICKET_READ`; a future authentication layer must obtain explicit tenant role policy before deployment. Conflict/revision behavior rejects and requires manual review; it does not rewrite or resolve source findings.
- **Test basis:** Java21 core tests and synthetic fixtures, as documented in `docs/phase-01/TEST-EVIDENCE-V0.md`. No application HTTP/DB/producer compatibility test has run.

### 2026-11-06 | DEC-2026-11-06-05 | PROVISIONAL ENGINEERING | JR-011–JR-015 | SLA and verification
- **Chosen:** Hold immutable upstream source dueAt and policy version. Known deadlines use UTC instants and only breach strictly after dueAt. Null source dueAt is UNKNOWN, never silently inferred from ingestion. No local pauses or reopen until approved policy; conflicting updates rejected for review.
- **Separation of duties:** Ticket work, independent retest and time-bounded risk approval require different explicit grants; a claimant cannot verify their own fix. Risk acceptance is not remediation or source finding erasure.
- **Rejected:** Calculate SLA from arbitrary severity, auto-pause on engineer requests, allow self-verification, treat an exception as resolved.
- **Impact/test/revert:** A local Java21 JDK-only domain module and synthetic versioned schema, not a signed tenant role matrix or producer SLA contract. Reverse phase-branch commits only; no migrations or production data.

### 2026-11-06 | DEC-2026-11-06-06 | PROVISIONAL ENGINEERING | JR-016–JR-020 | Offline metrics handoff
- **Chosen:** PatchIt emits `patchit-posture/0` aggregate-only JSON with explicit tenant, snapshot, UTC window, cutoff, asset population denominator, ticket status and SLA subtotals, and `PROVISIONAL_UNVERIFIED` completeness. No finding/log/ticket IDs in exported aggregates.
- **Rejected:** GaugeIt direct database/API dependency, ungrounded "complete" assertion, hidden denominators or cross-tenant mixing.
- **Reconciliation:** Require producer/consumer field review, source provenance manifests, authorization, retention/privacy and real integration test before phase acceptance. No deployment.

### 2026-11-06 | DEC-2026-11-06-07 | PROVISIONAL ENGINEERING | JR-020 | Risk expiry and retest evidence timing
- **Chosen:** Apply approvedAt-inclusive/expiresAt-exclusive temporal scope; reject locally issued risk waivers lasting longer than 90 days, clear old failed retest evidence at each new claimed fix, and avoid using future verification when computing an earlier clock snapshot.
- **Why:** A risk exception is not retroactive, cannot be practically perpetual, and old failed evidence must not be mistaken for a fresh fix claim.
- **Alternatives considered:** indefinite expiry (rejected, effectively permanent waiver); automatic self-retest carry-forward (rejected); no bound (rejected pending governance). The exact 90-day ceiling is **provisional and not owner approved**; reject incompatible source policy and reconcile before production.
- **Validation:** 4 new Java assertions added, 52 combined pass, other 7 synthetic fixtures pass as expected, no actual backend/DB acceptance.

### 2026-11-06 | Engineering choice DEC-2026-11-06-08 | JR-020 | Prevent retroactive posture aggregation
- **Chosen reversible solution:** Add `stateObservedAt` and `riskAcceptedAt` to local `TicketMeasure` (not to external GaugeIt JSON); fail closed if the status observation is after `sourceDataCutoff`, and count risk only from its approval instant through its exclusive expiry.
- **Why:** An expiry-only acceptance can be counted before authorization; present-day ticket status is not a trustworthy historical report when the state change occurred after the report cutoff.
- **Alternatives rejected:** Assume active risk from the expiry alone; silently apply present state to earlier cutoffs; claim reconstructed state history without persistent audit/replay.
- **Impact / test / rollback:** `sh scripts/test_session02.sh` exit 0, 55 assertions with three additional temporal tests, seven synthetic fixture expected outcomes plus generated output validation. Local Java record callers updated. Revert the JR-020 review commit if rejected; no migration/live data.
- **Unapproved gates:** No historical PostgreSQL audit state reconstruction, real producer/consumer field review, auth/tenant enforcement, or owner-approved waiver policy. INT-003 and DEC-03/04/07 remain provisional.

### DEC-2026-11-07-09 | Session 03 JR-022 | PROVISIONAL ENGINEERING: Boot and health
- Choose stable Spring Boot 4.1.2 (2026-10-23), Java21, fail-closed env and DB dependent actuator health with strict no-details responses; other routes denied. Not a production-approved policy. Rejected unsupported Boot 3.5.16 OSS branch and untested Boot 4.2 RC. Sources: Spring release 2026-10-23, Boot docs Flyway migration. Future owner review, HTTP tests and dependency CI required.

### DEC-2026-11-07-10 | Session 03 JR-027 | PROVISIONAL ENGINEERING: tenant-keyed schema
- Use a PatchIt-only PostgreSQL 16 `patchit` schema, Flyway V1, composite tenant FK/PK, explicit non-null owner UUID, immutable issuer/finding/export IDs and uniqueness per tenant×asset×issuer×finding. No hostname/IP merge and no implicit privileges. Domain labels and external issuer mapping remain provisional until JudgeIt and owner approval. Rejected a global cross-tenant source-identity UNIQUE and auto-generated prod tenants/privileges. Expected DB tests not performed; forward-only migration for future changes.

### DEC-2026-11-08-11 | Session04 JR-032 | Provisional DTO envelope
- **Recommended reversible approach:** Strict `patchit-domain/0` read-only/synthetic envelope and Java21 records; separate tenant, local ticket UUID, upstream finding UUID and issuer; no new HTTP mutation endpoints. Use strict JSON shape but enforce cross-object scope in constructors and eventual authenticated SQL service. V1 migrations remain immutable.
- **Alternatives rejected:** equating sourceFindingId with ticketId, trusting posted tenant IDs, extending JudgeIt producer schema unilaterally, or claiming schema validation is runtime authorization.
- **Review debt:** Human review/producer approval, Jackson DTO roundtrip and live DB/Flyway/tenant security pending; INT-004 still PROVISIONAL. Reviewer must approve the typed contract before DONE.

### DEC-2026-11-08-12 | Session04 JR-037 | Provisional health-only frontend and loopback dev stack
- **Chosen:** React19/Vite7/TypeScript read-only health shell, typed fail-closed client with strictly local `/api` path and explicit missing-env/network/invalid-response UI. Development ports bound 127.0.0.1; eliminate unused seed credentials. Production remains untouched and unapproved.
- **Rejected:** Fake assets/tickets or browser-local role auth, trust remote absolute API/CORS origins, expose DB to public interfaces, use production endpoints before server authorization, or merge without CI. Next proof: real npm lint/build, browser HTTP, Docker Compose/DB and security review. Official Vite v7 and React19 primary docs visited 2026-11-08, versions provisional; no lockfile or npm registry installation available.

### DEC-2026-11-08-13 | Session04 JR-040 | Phase02 gate and readiness
- **Recommendation:** Do not merge or deploy draft Phase02; 16/20 original JRs still IN REVIEW pending Maven, HTTP, PostgreSQL/Flyway, frontend npm/build/lint/browser, CI/security, genuine producer review and owner acceptance. Node/JDK synthetic success does not certify runnable stack. PR#2 no checks or reviewers reported.
- **Next safe approach:** START Session05 independently after controller advancement, stack Phase03 authentication work on unmerged Phase02 branch. Implement fail-closed local auth/tenant tests but do not claim production authorization until signed role matrix, backend/DB/CSRF negative evidence. Alternate: wait for sibling apps (unnecessary to safely develop isolated source); merge or deploy now (rejected as unsafe).
- **Provisional constraints:** INT-001–005; DEC03/04/07 pending; missing npm lockfile/registry install, full CI/DB/HTTP and browser. No automatic acceptance on control advancement.

### DEC-2026-11-09-14 | Session05 JR-042 | PROVISIONAL, auth/membership boundary
- Chosen: five named per-tenant membership roles, BCrypt identities provisioned out of band, server-owned session principal and default-CSRF; cookie HttpOnly/Secure/SameSite=Strict; no UI-supplied authority.
- Rationale: least privilege while DEC-03 signed matrix is pending. Roles allowed to read tenant scope, ASSET_OWNER may edit own asset, tenant administrator only within its own tenant; higher-risk retest/risk/import grants not assigned before approval.
- Alternatives rejected: global admin, trusting tenant in URL/body, creating a signup/role editing endpoint, disabling CSRF to simplify form login.
- Evidence/limitations: two strict Draft2020-12 synthetic fixture outcomes exit0, no runtime or independent review; revert unmerged phase branch if incompatible. Existing DEC-03 remains PENDING.

### DEC-2026-11-11-15 | Session06 JR-052 | Provisional CSRF, bounds and audit authority
- **Recommendation executed:** retain Spring session CSRF on login/logout/mutations; bounded request bodies, per-address temporary rate gate, immutable server-owned internal audit events; no external ticket/privilege-changing HTTP endpoints while DEC-03 unsigned.
- **Tradeoffs:** in-memory rate counters only protect one instance, not distributed floods; unknown-length unsafe streams require fail-closed policy until bounded body reading is fully tested. Do not rely on client roles or schema fixtures as authorization. Use PostgreSQL transaction with audit on subsequent internal state changes; prohibit arbitrary audit metadata/PII.
- **Review debt:** actual Spring version compilation, PostgreSQL migration V2 repair check, HTTP 403/413/429/no-mutation, real security review, owner role grants and tenant-scoped audit retention. This decision does not approve risk, role grants, imports or GaugeIt contract.

### DEC-2026-11-11-16 | Session06 JR-053/JR-060 | Broken V2 remediation and unverified release gate
- **Recommended safe action executed:** restore syntactically coherent BCrypt validation and one principals/memberships table definition in unpublished Phase03 V2; add separate candidate Flyway V3 audit table and DB append-only trigger. V1 left unchanged. Do not run against any database that has applied prior V2 without inspecting Flyway schema history and checksums and creating a forward-only reconciler if needed. Alternative of hiding malformed SQL or force-repairing an applied migration rejected.
- **Recommended safe UI:** Session-authoritative, read-only React board behind /api/auth/me and 401 expiry; no client-side grants, dynamic ticket edits, storage tokens, or fabricated asset content. Fix dev/nginx proxy /api prefix without changing backend routes. Separate future authentic browser and security review required; no acceptance on isolated Node tests. DEC-03 remains PENDING.
- **Real limits:** in-memory remote-address limiter only per JVM; declared body-size limits do not replace stream/proxy hardening, no HTTP/DB no-mutation tested. npm build exit2/no dependencies, lint exit127. Keep Phase03 PR draft and don't deploy or merge. Future JRs must verify real Spring/DB and signed role policy, source provenance and audit retention.

### DEC-2026-11-11-17 | Session07 JR-062 | Provisional offline JudgeIt importer
- **Recommendation selected:** `patchit-judgeit/0` as an explicitly PatchIt-local, replaceable strict envelope, not a freeze of JudgeIt's producer format. Trust configured producer namespace and server tenant separately from file fields; no automatic IP/hostname asset resolution, ticket mutation or public import until signed policy. Support only full ordered CVSS 3.1 vectors, score 0–10 without recomputing, UTC Z-second dueAt or null. Preserve source IDs/log provenance.
- **Alternatives rejected:** silently upgrade existing `patchit-provisional/0` to approved JudgeIt v1, infer identity from hostnames, use uploaded tenantId for permission, assume CVSS v4 conversions or issue tickets before asset identity approval.
- **Debt:** real producer schema, signature scheme, exact assetRef/tenant trust and role matrix DEC-03, actual Spring/DB tests and reviewer approval. Reconcile in INT-007; no release gate waived.

### DEC-2026-11-11-18 | Session07 JR-067 | Internal-only idempotent candidate journal
- **Recommended:** additive V4 (never rewrite applied V1–V3), insert tenant+issuer+export identity + full raw JSON/digest and source candidates in one transaction, replay exact bytes only and reject conflicting reuse, no ticket creation or public upload/role grants until accepted JudgeIt schema and DEC-03. Result patchit-import-journal/0 explicitly PENDING_ASSET_REVIEW.
- **Alternatives rejected:** source exportID as ticket ID, hash-only trust, automatic IP/hostname mapping, moving import data into JudgeIt database, posting unsigned payload to HTTP, and migration checksum repair without history check.
- **Review:** Real Spring and PostgreSQL atomic/no-duplicate, Flyway V2 checksums, import authorization, producer signature and reviewer acceptance pending. Proceed only with standalone reversible source/fixtures. Rollback unmerged source; applied migration requires forward-only change.

### DEC-2026-11-11-19 | Session07 JR-070 | Fail closed on corrupt replay and ensure transaction proxy eligibility
- **Selected fix:** Make TaskImportService non-final so @Transactional external calls can be class-proxied; compare existing persisted candidate count, exact raw payload and SHA256 before replay. Keep server-only feature default OFF, reject partial journal, never create remediation tickets before asset/grant approval. Alternative of trusting only original expected count rejected because corrupt/partial persisted state could look idempotent.
- **Evidence:** OpenJDK21 synthetic service 30 + JdbcTemplate-capture 20 pass, static 19 markers, not real Spring AOP/DB. Spring official proxy guidance accessed 2026-11-11 https://docs.spring.io/spring-framework/reference/core/aop/proxying.html; PostgreSQL16 ON CONFLICT https://www.postgresql.org/docs/16/sql-insert.html. Real migrations and concurrency remain IN REVIEW, DEC-03 and INT-007 provisional.

### DEC-2026-11-22-20 | JR-072 | Explicit asset binding preview
Use tenant and issuer scoped exact bindings for read-only review. Store and audit real binding decisions only after mapping authority and trusted source semantics are approved. No implicit IP, hostname or incoming UUID identity.

### DEC-2026-11-22-21 | JR-080 | Retain server gates and correct startup blockers
Use normal Spring class-based proxies for JdbcImportBatchRepository, TenantScopedRepository and transactional AuditService. Keep the review component outside routing until grants and producer trust are verified. Bound parsed score scale to avoid unsafe canonical expansion and ensure journal representability. Actual isolated Maven and PostgreSQL results and URLs are listed in the Session 08 review.

### DEC-2026-11-23-22 | JR-082 | Provisional asset enrollment
Use a tenant-scoped opaque UUID plus a separately supplied immutable exact external key, and explicit tenant-unique aliases. Preserve legacy V1 rows without inventing keys or environmental data. Keep enrollment internal and default-disabled until source authority and DEC-03 are accepted.

### DEC-2026-11-23-23 | JR-087 | Provisional asset team ownership
Track an independent owner-team tuple for enrolled PatchIt assets with a tenant-scoped team catalog, locked same-tenant admin changes, and transactional append-only history. Recommend seeking explicit assignment rules before any ticket reassignment or team-based authority. Keep the current owner principal boundary and default-disabled internal seam. DEC-03 remains pending.

### 2026-11-23 | Engineering choice | JR-097–JR-100 | Preserve retired asset identity

Use a default-disabled, tenant-scoped retirement event with an immutable actor, reason and timestamp. Keep aliases and tickets on the original asset and deny new finding links after retirement. Operational ownership status remains distinct. Keep replacement, merge and SLA transfer pending DEC-04 and signed authority. A due timestamp in a staged source record is not evidence that all SLA obligations can be moved. Verify with synthetic PostgreSQL tests. Applied database changes require forward migrations.


### 2026-11-24 | JR-102 | Ticket creation and replay\nUse the existing issuer-qualified unique key plus one exact reviewed journal binding. Snapshot the asset owner as initial assignee and preserve the first source link on replay. Keep creation internal and default-disabled pending DEC-03. A different revision or unbound historical row requires explicit review under DEC-04. Prior applied migrations stay unchanged.


### 2026-11-24 | JR-107 | Assignee work transitions\nUse the persisted owner snapshot and current active membership and require the exact assigned principal. Permit TRIAGE to IN_PROGRESS and IN_PROGRESS to AWAITING_RETEST. Keep the legacy start seam confined to unassigned historical rows. Reserve verification, risk, reassignment, optimistic revisions and public mutation routing for their designated gates. This prototype is default-disabled under DEC-03.

### 2026-11-24 | JR-112 and JR-117 | Ticket activity and operation receipts

Keep activity text and attachment descriptions local and append-only. Use the current assigned operator model and existing default-disabled workflow switch while DEC-03 is open. Reuse the audit journal for versioned transition receipts, expose an internal conflict without altering the public GET shape, and keep historical revision zero on migration without reconstructing past operations. The migration guard covers current state and assignee changes. Phase 07 must review which active SLA updates participate in versioning. Retention, managed artifact reference intake, public routes and new authorization grants remain review items.

### 2026-11-25 · JR-122

Version the provisional intake separately, preserve exact UTC whole-second deadlines and source IDs, and keep v0 unknown metadata null. Read through the immutable reviewed ticket binding under a separate default-disabled switch. No new public privileges.

### 2026-11-25 · JR-127

Keep provisional server-clock calculation isolated from ticket writes. Use explicit versioned calendars, actual elapsed time within local windows, expiring pause permits and monotonic transitions. Owner decisions on operational rules and actor authority are pending.

### Session 14 · Escalation and history preview

Use an isolated tenant-scoped outbox for one immutable routing decision per ticket and a bounded retry state machine. Reuse exact source record joins and the active-membership check. Keep the service unregistered and ship no delivery provider or worker while clock persistence, authorization and routing approval are pending.

### 2026-11-26 · JR-142 and JR-147 · Independent retry and verdict prototype

Keep the new flow unregistered. Bind fix evidence to the current assignee and an active, different tenant verifier. Bind the verifier's judgment to that exact request and revision and keep one immutable result. Use an explicit provisional policy, separate evidence references and separate observation and receipt times. Failed judgments return to IN_PROGRESS. A pass resolves with a version increment and audit in the same transaction. Exact retries return the original evidence and revision. Retain historical tickets without inventing verification. Before routing, approve DEC-03, reconcile the older evidence-free Awaiting Retest transition and obtain approved method, evidence custody, retention and SLA outcome integration. See the Session 15 review.

### 2026-11-26 | Engineering choice | JR-152–JR-155 | Explicit recurrence anchored to verification
- A separately disabled internal command provisionally requires the original active independent verifier, the latest passed verification and a distinct observation reference. Preserve the original ticket UUID, imported SLA and provenance.
- DEC-03/04 approval, authorized replacement-verifier policy, evidence custody and trusted upstream linkage remain pending. An import revision never implicitly reopens a ticket.

### 2026-11-26 | Engineering choice | JR-157–JR-160 | Expiring exception scoped to a ticket revision
- Retain a local exception separately from the ticket workflow. A designated same-tenant approver distinct from the assignee can record an exception for the assignee's current ticket revision. A fresh approval is required for a renewed exemption or changed scope. The 90-day cap and expiry boundary use the earlier provisional DEC-07 policy.
- DEC-03 and DEC-07 remain open for operational grants, policy, privacy, recertification and any metrics impact. Keep the backend service unregistered.


### Session 17 · JR-162 · Opt-in board preview

Use a bounded scoped snapshot, a native Start work button and a revisioned command under the existing assignee policy. Keep the preview and workflow default-disabled. Explicitly limit the command to starting work while legacy evidence-free retest and DEC-03 remain pending.


### Session 17 · JR-167 · Ticket detail visibility

The opt-in detail viewer requires the active assigned administrator to preserve the overlap between the existing administrator provenance and assigned activity scopes. Use paged audit events and plain-text remediation notes. Keep locator tokens and risk rationale private.

### 2026-11-27 · Session 18 operator previews

Keep expanded asset and filtered ticket data default-disabled. Require current tenant administrator membership for the new read projections. Require both preview switches for ticket search because the filters can disclose asset ownership and aliases. DEC-03 remains pending for broader operators. Preserve existing unfiltered board behavior, workflow capabilities and immutable JudgeIt provenance.

Use literal text matching and bound team/state parameters. Bound every page, sort on immutable UUIDs and revalidate cursor context and membership on the server. Each page and count share a snapshot. Subsequent requests may reflect operator changes to the matching rows.

### 2026-11-28 | DEC-08 follow-up | Provisional UTC monthly cohort

Use one complete UTC calendar month and one repeatable-read database snapshot. Expose the cutoff and observation time separately. Exclude unenrolled and retired assets from the denominator and missing exact provenance from the ticket cohort. Publication, coverage/freshness attestation, MTTR, source authority and cross-app compatibility remain pending owner and independent review.

### 2026-11-28 | DEC-08 follow-up | Measured closures and separate outcomes

Choose durable independent passing verifications for closure and one latest in-window sample per ticket for elapsed-wall-clock MTTR. Reopening is separate activity and can return a ticket to open exposure. Match V15 breach observations to the bound source due date. Apply active risk only to the eligible open revision. Product and GaugeIt owners still need to approve the methodology, publication identity, source freshness and privacy rules.

### 2026-11-28 · DEC-08 · Draft posture publication identity

Use a content-derived ID and stable JSON for an unchanged projection. A changed projection in the same month needs explicit reconciliation. Keep source freshness unverified and availability default-disabled pending disclosure and publication approval.


### 2026-11-29T02:09:01Z · JR-202

Exercise authenticated loopback HTTP and actual internal import/retest services with synthetic data. Preserve the default-off seams and existing route ownership. Revisit filename intake and evidence custody after DEC-03 approval.


### 2026-11-29T02:15:20Z · JR-207

Use a fresh loopback-only target and a private synthetic bundle. Compare actual migration history and content after restore, with a separate trusted ledger and freshness threshold supplied by the caller. Evidence files are an isolated fixture for opaque references pending approval of live custody, retention and recovery thresholds.

### Session 22 (2026-11-29) | Operational signals and CI gate candidate

Adopt a candidate source-only CI gate with full action SHA pins, immutable image digests and disposable fixtures. Require the aggregate job after hosted verification and repository approval. Keep scanner or setup errors visible and avoid suppressions. Keep source and tenant evidence out of operational telemetry using enumerated labels, server trace IDs and bounded per-process samples. A risk policy disclosure is read-only under the existing role, evidence and policy decisions. Review alert routing, retention, security and screen reader behavior before release.

### Session 23 · DEC-04/08 · Preserve provenance at the offline boundaries

Use the existing producer-owned legacy projection for synthetic receiver verification and the existing internal services for ticket creation. Keep the native JudgeIt format outside the receiver until policy and compatibility are approved. Probe GaugeIt with the exact original bytes, preserving the unsigned assurance and source cutoff. Translating to GaugeIt's synthetic namespace would conceal the measured mismatch. Keep release gates in force.


### 2026-12-01T06:08:31.281Z · JR-232

Use the existing workflow and test owners. A Maven exit code can be green with guarded scenarios skipped, so CI must assert those named cases instead of treating successful compilation as coverage.


### 2026-12-01T06:12:33.282Z · JR-237

Keep release evidence separate from deployment. Report checked structure and evidence references while requiring independent attestation and preserving all unresolved suite decisions.


### 2026-12-01T06:16:08.608Z · JR-234

The 250-task and 30-second limits exercise a repeatable workload. The actual release workload, performance and memory criteria remain subject to owner acceptance.


### 2026-12-01T06:22:51.022Z · JR-235

Keep the existing pinned nginx base and set an explicit unprivileged user. Align the container-only port and writable runtime paths with the official NGINX unprivileged guidance. Preserve scanner scopes and the public route layout.
