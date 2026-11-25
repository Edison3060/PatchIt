# PatchIt: authoritative 240-JR step register

All source tasks begin NOT STARTED, including any existing scaffolding. Update every affected row and append to STEP-LOG after each JR attempt, then commit/push it with the source/tests/HANDOFF. Status values: NOT STARTED, IN PROGRESS, IN REVIEW, BLOCKED, DONE. Use VERIFIED NO CHANGE as a result note for verified already-satisfied requirements, not as an untested assumption.

| JR | Original task title | Session | Status | Evidence / Git SHA | Updated UTC |
|---|---|---:|---|---|---|
| JR-001 | Inventory Remediation app ownership inputs | 01 | DONE |Inventory verified via GitHub main tree (58 entries), contents backend/.github=404, PRs=[]; docs/phase-01/REQUIREMENTS-INVENTORY.md; checkpoint b983387d556c3622229b00972f734b9fe01700a9 | 2026-11-06 |
| JR-002 | Freeze Remediation app ownership interface | 01 | IN REVIEW |docs/phase-01/OWNERSHIP-BOUNDARY-PROPOSAL.md; DEC-2026-11-06-01 scope approved; typed JSON/reviewer/producer fixture still unapproved; checkpoint ac83ce73a36a5ae6473102d9b7500e1470799f07; follow-up checkpoint c056da67b8ca2474bfeace51484b91aca836c045; v0 local schema and fixtures, compatibility unverified; latest provisional checkpoint cc58c14c3a65a46f45c6a29d21e8e39e0492890c | 2026-11-06 |
| JR-003 | Implement Remediation app ownership owner | 01 | IN REVIEW |Missing approved interface, backend, auth/tenant model; no migration or service; checkpoint 74740e06f6fe5b8ebb124378f67965be0cd02fd5; owner policy approved, runtime/contract still blocked; follow-up checkpoint b78ff24a2385f6f6da25c702387092c5c780e139; Java21 JDK-only domain source compiled locally, persistence/HTTP not integrated; latest provisional checkpoint 4593cf06a1bf1a683d52786a49b695a0831fcdac | 2026-11-06 |
| JR-004 | Test Remediation app ownership happy case | 01 | IN REVIEW |No signed scope matrix, tenant DB/HTTP/audit/browser service; O-1/O-2 are unexecuted scenarios; checkpoint 399a2f374ef1698f6b64154c65724b4cc14fa48d; owner policy approved, runtime/contract still blocked; follow-up checkpoint 81951fe8532f95f6a7818702df52e226c20e8dc7; offline JSON parser adapter implemented, positive domain assertions local, no HTTP/DB yet; latest provisional checkpoint d737f3136b08837205be6ce5e3fade33b8175054 | 2026-11-06 |
| JR-005 | Test Remediation app ownership failure case | 01 | IN REVIEW |No backend to reject CVSS rescoring/PLogIt access; O-3/O-4/O-5 not run; checkpoint 86db089db371f0ae434fbcce5b5bdc53f5eb4150; owner policy approved, runtime/contract still blocked; follow-up checkpoint 6d67603d8321be38a4e711452deb92f1802ecdf3; 1044 synthetic local JDK21 assertions incl rejection/race, no HTTP/DB integration; latest provisional checkpoint fae7f73c7b4922a527485300d50232be890298dc | 2026-11-06 |
| JR-006 | Inventory Asset and ticket cardinality inputs | 01 | DONE |REQUIREMENTS-INVENTORY.md JR-006 section; ASSET-CARDINALITY-PROPOSAL.md; DEC-2026-11-06-02 pending; checkpoint 5d46757e541395569990f1890527217f9578b3ca | 2026-11-06 |
| JR-007 | Freeze Asset and ticket cardinality interface | 01 | IN REVIEW |DEC-2026-11-06-02 pending; no signed identity/cardinality schema or producer fixtures; checkpoint a089039873cccecafdbbb9f7e74faf31bcde702e; DEC-2026-11-06-02 core policy approved, remaining contract/runtime blockers; follow-up checkpoint 6c173b18c2ccae7d989ace4c7f2eb292b55cb07a; local v0 DTO/JSON/cardinality fields, issuer namespace check, external conformance pending; latest provisional checkpoint 05999d6a48d753d4cb4f7fff48eb3250225513d5 | 2026-11-06 |
| JR-008 | Implement Asset and ticket cardinality owner | 01 | IN REVIEW |Approved JR-007 interface and backend missing; no service/migration compiled; checkpoint cdc0b8fbeb7a6d1678661cc4e4befa6e477b0211; DEC-2026-11-06-02 core policy approved, remaining contract/runtime blockers; follow-up checkpoint 0eaeb1e0162f060c6e52e6fd1ff08f3e341c96ac; RemediationCore implements tenant assets and finding×asset tickets, JDK21 tests; SQL/HTTP integration pending; latest provisional checkpoint 422440d185aba288f5d29857b5942cad0481b7e6 | 2026-11-06 |
| JR-009 | Test Asset and ticket cardinality happy case | 01 | IN REVIEW |No app to run C-1/C-2: two-asset success or idempotent repeat import; checkpoint 9a539ff614d738c43a140cfce5e31b6ab0d4c4d0; DEC-2026-11-06-02 core policy approved, remaining contract/runtime blockers; follow-up checkpoint 8eb69633f89fab52c9bfcaec69251993d9561c56; 2 assets->2 stable tickets, repeat import and differing exportId retained, local assertions pass; DB/API pending; latest provisional checkpoint d5ff03061719fc83425dbca29dc9c0ab96d04ddf | 2026-11-06 |
| JR-010 | Test Asset and ticket cardinality failure case | 01 | IN REVIEW |No app to run C-3–C-7: ambiguity/IP reuse/cross-tenant/race negatives; checkpoint b037c2d2323e930728356a8483802c60776caf42; approved no-hostname/IP auto-merge policy; negative/race runtime absent; follow-up checkpoint 09b12b8b7830dc055f20d4d42b2e1601ca3692a5; 1047 local JDK21 assertions incl 40 queued imports with 8 simultaneous, 1000 malformed inputs; SQL/API pending; latest provisional checkpoint 771009fcad99b6a30fe66c0413d9d2d28725bb05 | 2026-11-06 |
| JR-011 | Inventory SLA and verification policy inputs | 02 | DONE | docs/phase-01/SLA-POLICY-INVENTORY.md, source inventory; checkpoint 90757766ab680352c1bf215fa2f40cfa6ee0cd1a | 2026-11-06 |
| JR-012 | Freeze SLA and verification policy interface | 02 | IN REVIEW | Local Draft2020-12 valid-sla.json accepted; no JudgeIt real producer conformance; INT-002; checkpoint beefa5d0d6448edd451bae71e2ee069048d1aead | 2026-11-06 |
| JR-013 | Implement SLA and verification policy owner | 02 | IN REVIEW | JDK21 standalone compiled, SQL/HTTP pending; INT-002; checkpoint 70511749303747252dbd57b44ea5b1a8bffe7360 | 2026-11-06 |
| JR-014 | Test SLA and verification policy happy case | 02 | IN REVIEW | 5 local happy assertions pass; INT-002; checkpoint b989855a319fa59d231ce5063638185f5a286376 | 2026-11-06 |
| JR-015 | Test SLA and verification policy failure case | 02 | IN REVIEW | 6 local negative assertions and schema negatives pass; INT-002; checkpoint 6b5b52736a5daa254d3ccea172fc47723c4d74f9 | 2026-11-06 |
| JR-016 | Inventory Two handoff ownerships inputs | 02 | DONE | Handoff inventory; real producer/consumer not implemented; INT-001/003; checkpoint f7f493592eeb23c9e0be4a02b5fb77e3046ee91c | 2026-11-06 |
| JR-017 | Freeze Two handoff ownerships interface | 02 | IN REVIEW | Schema and review packet; synthetic v0 only; checkpoint 293881893aa57f4991772bb0ecec6df8bfcab938 | 2026-11-06 |
| JR-018 | Implement Two handoff ownerships owner | 02 | IN REVIEW | Compiling JDK21 local exporter; production wiring pending; checkpoint f340426736dd6034df935b7b231eb7d6f827884e | 2026-11-06 |
| JR-019 | Test Two handoff ownerships happy case | 02 | IN REVIEW | 48 synthetic assertions and positive aggregate fixture; no real GaugeIt; checkpoint 991e69d6f6911dc81f6e184ea650f206ae4347d5 | 2026-11-06 |
| JR-020 | Test Two handoff ownerships failure case | 02 | IN REVIEW | Local temporal review: post-cutoff state rejected; waiver requires approval time and cannot count retroactively; JDK21 55 assertions, 2 valid/5 invalid schema fixtures and generated output PASS (exit 0); blobs 43d6b34b8b8206e41012459d6645a60a039ca77f/a7b90b662ed46fc431a50c4da1a44cec9669eb33; original checkpoint c7d7061cae60a3ee706fcf60a56d32d983f4ad73, review 55a53fa6be25a229bd375fbde4df7ec1687a9af3, follow-up checkpoint f6ba550ecd75c7514fe38548f6dd2ced8c914264; INT-003 pending real HTTP/SQL/CI/GaugeIt | 2026-11-06 |
| JR-021 | Inventory Backend scaffold and health inputs | 03 | DONE | Actual tree inventory captured in docs/phase-02/FOUNDATION-INVENTORY.md; missing POM, application, migrations, Dockerfile; Maven/psql/Docker unavailable (commit checkpoint JR-021) | 2026-11-07 |
| JR-022 | Freeze Backend scaffold and health interface | 03 | IN REVIEW | Typed minimal health schema + synthetic valid/invalid fixtures authored; independent reviewer and actual HTTP acceptance pending (commit checkpoint JR-022) | 2026-11-07 |
| JR-023 | Implement Backend scaffold and health owner | 03 | IN REVIEW | Spring Boot 4.1.2 Maven scaffold, actuator health and deny-by-default security written; local pure JDK config compiled but `mvn test`/HTTP/DB not executable (commit checkpoint JR-023) | 2026-11-07 |
| JR-024 | Test Backend scaffold and health happy case | 03 | IN REVIEW | Offline valid fixture and JDK configuration success pass; real `mvn test` boot + HTTP 200 /actuator/health cannot run (mvn/DB absent); JR-024 Git checkpoint | 2026-11-07 |
| JR-025 | Test Backend scaffold and health failure case | 03 | IN REVIEW | 8 synthetic invalid env configurations and schema response credential leak rejected; DB outage/JDK incompatibility HTTP startup not exercised; JR-025 Git checkpoint | 2026-11-07 |
| JR-026 | Inventory Database migration baseline inputs | 03 | DONE | Real branch tree inspected; migration directory and PostgreSQL runtime missing, Docker Compose Postgres16 candidate only; inventory in docs/phase-02/DB-INVENTORY.md; checkpoint JR-026 | 2026-11-07 |
| JR-027 | Freeze Database migration baseline interface | 03 | IN REVIEW | Provisional typed row contract, strict local JSON Schema and positive/null-owner negative fixtures; reviewer approval and real database validation pending; checkpoint JR-027 | 2026-11-07 |
| JR-028 | Implement Database migration baseline owner | 03 | IN REVIEW | V1 PostgreSQL DDL creates tenants/assets/batches/tickets composite scoped PK/FKs, source uniqueness and immutable-source triggers; compile/migrate with PostgreSQL not executed; checkpoint JR-028 | 2026-11-07 |
| JR-029 | Test Database migration baseline happy case | 03 | IN REVIEW | Guarded two-tenant seed and persistence-read SQL fixtures added; offline schema/static tests pass; actual fresh Flyway run + preserved batch after restart unexecuted; JR-029 Git checkpoint | 2026-11-07 |
| JR-030 | Test Database migration baseline failure case | 03 | IN REVIEW | Seven fail-closed SQL negative cases (including issuer/batch mismatch) authored, 12 static DDL markers and exact test-DB prefix guard pass; real PostgreSQL/Flyway/rollback not executed; JR-030 Git checkpoint | 2026-11-07 |
| JR-031 | Inventory Source and domain DTO contracts inputs | 04 | DONE | Verified baseline tree/roadmap and missing DTO paths; docs/phase-02/DTO-INVENTORY.md and JR-031 original commit ac8bf78b87a146fc0ef3e362a517f9732244f278 | 2026-11-08 |
| JR-032 | Freeze Source and domain DTO contracts interface | 04 | IN REVIEW | Strict patchit-domain/0 JSON Schema and valid/no-owner/invalid-state fixtures committed at 678ed00a4c8d12e00bd98e09930165f6bc4113ee; synthetic 3 fixture checks exit0; independent reviewer and real interoperability pending | 2026-11-08 |
| JR-033 | Implement Source and domain DTO contracts owner | 04 | IN REVIEW | JDK21 domain DTO records, tenant/provenance validation; 15 offline Java assertions on authored mirror, Maven/Jackson/DB pending; commit JR-033 | 2026-11-08 |
| JR-034 | Test Source and domain DTO contracts happy case | 04 | IN REVIEW | JDK21 15 checks and jsonschema4.26.0 1 valid/2 invalid synthetic fixtures pass; no Jackson roundtrip or live DB; JR checkpoint | 2026-11-08 |
| JR-035 | Test Source and domain DTO contracts failure case | 04 | IN REVIEW | Missing owner, cross-tenant asset/ticket and invalid ref negatives rejected by 15 offline JDK checks; DB FK/unauthorized mutation unverified; JR checkpoint | 2026-11-08 |
| JR-036 | Inventory Frontend skeleton and local stack inputs | 04 | DONE | Actual tree confirms frontend/src/App.tsx, package manifest and Dockerfiles absent; preexisting Compose db/app template inspected; inventory documented; JR checkpoint | 2026-11-08 |
| JR-037 | Freeze Frontend skeleton and local stack interface | 04 | IN REVIEW | Provisional React19/Vite7 TypeScript health shell API and same-origin /api, strict health fixtures; reviewer, npm/Compose acceptance pending; JR checkpoint | 2026-11-08 |
| JR-038 | Implement Frontend skeleton and local stack owner | 04 | IN REVIEW | React/Vite read-only health shell, typed same-origin client, Dockerfiles, localhost-only Compose ports; API typecheck exit0, full npm/Compose pending; JR-038 checkpoint | 2026-11-08 |
| JR-039 | Test Frontend skeleton and local stack happy case | 04 | IN REVIEW | Node22 4/4 PASS, JDK21 15 checks and JSON 3 fixtures PASS, standalone API tsc exit0; full npm build exit2 and lint exit127 (dependencies absent), browser/Compose NOT RUN; JR-039 checkpoint | 2026-11-08 |
| JR-040 | Test Frontend skeleton and local stack failure case | 04 | IN REVIEW | Node22 missing env/hostile path, HTTP/network/DOWN/secret-response rejection PASS (4 test cases); browser/backend/Compose negative integration NOT RUN; JR-040 checkpoint | 2026-11-08 |
| JR-041 | Inventory User session and membership inputs | 05 | DONE | Verified Phase03 original JR and Phase02 source: health-only FoundationSecurity; missing AuthController, account/membership tables, role grants and HTTP tests; docs/phase-03/AUTH-INVENTORY.md; GitHub tree 196 paths | 2026-11-09 |
| JR-042 | Freeze User session and membership interface | 05 | IN REVIEW | patchit-session/0 Draft2020-12 schema, valid/invalid role fixtures; python jsonschema4.26.0 2 expected outcomes exit0; role matrix/reviewer pending | 2026-11-09 |
| JR-043 | Implement User session and membership owner | 05 | IN REVIEW | Flyway V2, Spring Security form login/BCrypt, session/CSRF/logout/me, scoped principal lookup; javac21 LoginScope 10 cases exit0; Maven/PostgreSQL/HTTP unrun and DEC-03 reviewer pending | 2026-11-09 |
| JR-044 | Test User session and membership happy case | 05 | IN REVIEW | Local HTTPS only auth HTTP smoke script authored, sh -n exit0; JDK21 LoginScope 1 valid check pass; real login/logout/role/session-expiry/DB not executed (no Maven/DB/seed/TLS) | 2026-11-09 |
| JR-045 | Test User session and membership failure case | 05 | IN REVIEW | JDK LoginScope rejects 9 malformed logins; sh -n negative HTTP script exit0; 401 anonymous/fake cookie handler and SQL bcrypt CHECK corrected; live HTTP/cookie/DB/race NOT RUN | 2026-11-09 |
| JR-046 | Inventory Tenant-safe repository queries inputs | 05 | DONE | Verified V1 composite tenant keys, assets owner UUID, absence of actual Jdbc repositories and TenantGuard at Phase02 baseline; docs/phase-03/TENANT-QUERY-INVENTORY.md | 2026-11-09 |
| JR-047 | Freeze Tenant-safe repository queries interface | 05 | IN REVIEW | patchit-tenant-query/0 strict internal fixture schema 1 valid/1 invalid expected exit0; no owner-approved DEC-03 role matrix, no real SQL/HTTP or reviewer | 2026-11-09 |
| JR-048 | Implement Tenant-safe repository queries owner | 05 | IN REVIEW | TenantGuard + ActiveMembership + parameterized scoped repository/GET controller; javac21 10 login + 13 guard checks exit0; Maven/SQL/HTTP/reviewer unverified; writes not routed pending DEC-03 | 2026-11-09 |
| JR-049 | Test Tenant-safe repository queries happy case | 05 | IN REVIEW | Java21 TenantGuard 13 checks and GitHub static SQL six checks PASS; guarded disposable SQL positive fixture authored but psql/HTTP/DB/audit NOT RUN, HTTP writes disabled pending DEC-03 | 2026-11-09 |
| JR-050 | Test Tenant-safe repository queries failure case | 05 | IN REVIEW | JDK21 13 guard checks + GitHub six static SQL checks PASS; sh -n IDOR HTTP script exit0; cross-tenant/wrong-owner SQL fixture authored; actual PostgreSQL/HTTP/no-mutation NOT RUN, DEC-03 pending | 2026-11-09 |
| JR-051 | Inventory CSRF, API limits and audit inputs | 06 | DONE | Verified default Spring CSRF, /api/auth/csrf, no audit service/table/size or flood bounds, V2 SQL corrupted; docs/phase-03/CSRF-AUDIT-INVENTORY.md; GitHub tree 233 entries | 2026-11-11 |
| JR-052 | Freeze CSRF, API limits and audit interface | 06 | IN REVIEW | Draft patchit-audit/0 internal schema, 1 valid + 1 secret-bearing invalid fixture accepted/rejected by Python jsonschema4.26.0 exit0; no reviewer/DEC-03 signoff | 2026-11-11 |
| JR-053 | Implement CSRF, API limits and audit owner | 06 | IN REVIEW | JDK21 SecurityBudget/WindowLimiter 19 tests exit0, static V2/V3 DDL markers; Spring filter, @Transactional AuditService + V3 authored; Maven/psql/Flyway/HTTP/CI unavailable | 2026-11-11 |
| JR-054 | Test CSRF, API limits and audit happy case | 06 | IN REVIEW | OpenJDK21 isolated compilation of real AuditService against 5 minimal stubs, 12 expected positive/zero-row/failure cases PASS exit0; no actual Spring/transaction/JDBC/DB/CSRF | 2026-11-11 |
| JR-055 | Test CSRF, API limits and audit failure case | 06 | IN REVIEW | JDK21 concurrent 70 requests only 30 accepted, 8 negative budget/window assertions exit0; guarded HTTP script sh -n exit0, default env refusal exit2; actual CSRF/413/429 no-mutation HTTP/DB NOT RUN | 2026-11-11 |
| JR-056 | Inventory Protected React navigation inputs | 06 | DONE | Verified health-only App.tsx, no Login/board/session API, Vite /api prefix rewrite breaks Spring /api/auth/me; actual source+package inspected; docs/phase-03/REACT-NAV-INVENTORY.md | 2026-11-11 |
| JR-057 | Freeze Protected React navigation interface | 06 | IN REVIEW | Reused patchit-session/0 strict response, documented 401/403/expired/deep-link/CSRF/proxy contract; Python jsonschema4.26.0 1 accept/1 reject exit0; reviewer/DEC-03 pending | 2026-11-11 |
| JR-058 | Implement Protected React navigation owner | 06 | IN REVIEW | Login/Board server-session-only React + CSRF client + Vite/nginx fix, Node22 seven tests pass, isolated API tsc exit0; no full React deps/build/lint/browser/HTTP | 2026-11-11 |
| JR-059 | Test Protected React navigation happy case | 06 | IN REVIEW | Node22 14 tests incl 7 synthetic auth + 3 static navigation and 4 health pass exit0; standalone API tsc exit0; npm build exit2 missing vite/client, lint exit127 missing eslint; no real browser | 2026-11-11 |
| JR-060 | Test Protected React navigation failure case | 06 | IN REVIEW | Node22 20 tests incl 6 expired/forged/deep-link mocked negatives pass exit0; API tsc exit0, npm build exit2 and lint exit127, no browser/real HTTP/DB/CSRF | 2026-11-11 |
| JR-061 | Inventory JSON Schema and fixtures inputs | 07 | DONE | Actual Phase03 source/schema inspected: existing patchit-provisional/0 adapter and V1 import_batches, NO TaskParser/remediation-tasks.schema.json, genuine JudgeIt export or approved schema; JudgeIt Phase04 contracts list no remediation-tasks file; GitHub source GET, JDK21; no HTTP/DB. docs/phase-04/IMPORT-INVENTORY.md | 2026-11-11 |
| JR-062 | Freeze JSON Schema and fixtures interface | 07 | IN REVIEW | Provisional patchit-judgeit/0 strict JSON Schema, valid+invalid synthetic fixtures, Python jsonschema4.26.0 Draft2020-12 1 accepted/5 rejected exit0 after fixing a malformed initial UUID pattern; reviewer and genuine signed JudgeIt producer approval ABSENT | 2026-11-11 |
| JR-063 | Implement JSON Schema and fixtures owner | 07 | IN REVIEW | JDK21 pure-source TaskParser strict offline schema/tenant/issuer/UTC/vector/hash; `sh scripts/test_session07_parser.sh` 34 assertions PASS exit0 on synthetic fixture; no Maven/Spring compile, producer approval or real DB/API | 2026-11-11 |
| JR-064 | Test JSON Schema and fixtures happy case | 07 | IN REVIEW | Python jsonschema4.26.0 Draft202012 valid synthetic fixture ACCEPT + 9 expected fields exit0; JDK21 parser 34 assertions exit0, immutable source/hash proven locally. Actual signed producer JSON, HTTP, DB/audit and browser NOT RUN | 2026-11-11 |
| JR-065 | Test JSON Schema and fixtures failure case | 07 | IN REVIEW | Python jsonschema4.26.0 13 malformed synthetic fixture cases rejected exit0; Java21 TaskParser 34 assertions incl duplicate key, wrong tenant/issuer, UTC/vector/version/size rejection exit0; no live HTTP/DB no-mutation, signed producer or CI | 2026-11-11 |
| JR-066 | Inventory Atomic source import journal inputs | 07 | DONE | GitHub V1/V2/V3 source and RemediationCore inspected; V1 unique issuer/export but NO raw payload/hash, source record journal or atomic DB service; docs/phase-04/JOURNAL-INVENTORY.md, actual database not tested | 2026-11-11 |
| JR-067 | Freeze Atomic source import journal interface | 07 | IN REVIEW | Internal patchit-import-journal/0 schema + valid/invalid fixtures Python jsonschema4.26.0 accepts/rejects 2 cases/4 assertions exit0; 1-way source candidate staging contract, reviewer/real Postgres and DEC-03 approval absent | 2026-11-11 |
| JR-068 | Implement Atomic source import journal owner | 07 | IN REVIEW | Additive V4 immutable tenant/source journal + JDBC repository/transactional internal TaskImportService default disabled; OpenJDK21 isolated compile PASS with minimal Spring/JDBC stubs, mock 28 assertions + static 17 markers locally PASS; real Maven/DB/Flyway/audit/CI NOT RUN | 2026-11-11 |
| JR-069 | Test Atomic source import journal happy case | 07 | IN REVIEW | OpenJDK21 exact production service/repo/parser isolated compile + 28 fake-store assertions (first 2 candidates, repeat same batch UUID/no duplicate writes) exit0; 17 SQL/source static markers, 4 JSON result checks exit0. Real PostgreSQL/Flyway transaction/audit and producer fixture NOT RUN | 2026-11-11 |
| JR-070 | Test Atomic source import journal failure case | 07 | IN REVIEW | JDK21 fake-store 30 + stubbed JDBC SQL 20 + parser34 assertions exit0; Python 19 static DDL/source checks, 13 invalid schema outcomes exit0. Guarded SQL fixture authored, sh -n exit0 and default refusal exit2; actual Spring/Postgres/Flyway transactional rollback/no-mutation/CI NOT RUN | 2026-11-11 |
| JR-071 | Inventory Finding-to-asset mapping inputs | 08 | DONE | Pinned source 5a747fe2: four target source paths returned GitHub HTTP 404; Phase 04 parser, journal, V1 assets, V4 records and approved asset identity policy are present. JudgeIt Phase 04 producer schema path returned 404. | 2026-11-22 |
| JR-072 | Freeze Finding-to-asset mapping interface | 08 | IN REVIEW | Contract defines MATCHED, UNMATCHED and AMBIGUOUS fixtures and the tenant-plus-issuer boundary. Independent reviewer and live binding authority are pending. | 2026-11-22 |
| JR-073 | Implement Finding-to-asset mapping owner | 08 | IN REVIEW | OpenJDK 21.0.13 compiler module with -source 21 -target 21 compiled TaskParser, ImportedFinding and AssetMatchService (exit 0). | 2026-11-22 |
| JR-074 | Test Finding-to-asset mapping happy case | 08 | IN REVIEW | TMPDIR=$PWD/.run-tmp sh scripts/test_session08.sh, OpenJDK 21.0.13, 8/8 checks, exit 0. Session 07 synthetic valid-remediation.json yields one exact match and one unresolved finding with unchanged source records. | 2026-11-22 |
| JR-075 | Test Finding-to-asset mapping failure case | 08 | IN REVIEW | TMPDIR=$PWD/.run-tmp sh scripts/test_session08.sh, 16/16 checks, exit 0. Duplicate hostname, shared IP, foreign tenant/issuer, ambiguous explicit binding, UUID-shaped reference and case mismatch yielded the expected unresolved results. | 2026-11-22 |
| JR-076 | Inventory Import review and error UI inputs | 08 | DONE | Pinned phase HEAD and GitHub contents show Imports.tsx and ImportController.java absent (HTTP 404). Inspected App, Board, FoundationSecurity, ActiveMembership, TaskImportService and V4. Baseline Node 24 suite 20/20, frontend build and lint exit 0. | 2026-11-22 |
| JR-077 | Freeze Import review and error UI interface | 08 | IN REVIEW | Node 24 parsed both authored fixture files (exit 0). The contract requires counts and provenance for review, and a fixed error code with no source fields for rejection. Semantic validation and independent review pending. | 2026-11-22 |
| JR-078 | Implement Import review and error UI owner | 08 | IN REVIEW | OpenJDK 21 compiler source/target 21, npm --prefix frontend run build and npm --prefix frontend run lint all exit 0. TypeScript included the Imports component. Maven test stopped before compilation because it could not resolve the Spring Boot parent. | 2026-11-22 |
| JR-079 | Test Import review and error UI happy case | 08 | IN REVIEW | TMPDIR=$PWD/.run-tmp sh scripts/test_session08.sh: 16 mapper and 7 preview checks exit 0. node --test frontend/tests/import-preview.test.mjs: 2/2, exit 0, real React server rendering. Full frontend suite 22/22; corrected Vite test dependency-scan shutdown warning on focused rerun. | 2026-11-22 |
| JR-080 | Test Import review and error UI failure case | 08 | IN REVIEW | OpenJDK 21: 16 mapper and 16 preview checks pass. Node 24: 24/24 plus build and lint. Maven 3.9.11: 2/2, including real Spring Boot 4.1.2, PostgreSQL 16.14 and Flyway V1–V4. Unauthorized upload returned HTTP 401 with no source data or rows. SQL rollback fixture, two-thread replay, changed replay and second-row failure passed. Chromium startup failed on a denied socket. Earlier JR-07 checks reran successfully with optional RFC3339 validator installed. | 2026-11-22 |
| JR-081 | Inventory Asset primary identity inputs | 09 | DONE | GitHub contents at d5fa3d83e found V1–V4, TenantScopedRepository and session-08 explicit matches. Asset.java and the JudgeIt schema on its default and Phase 04 branches returned HTTP 404 as expected for the missing candidate paths. DEC-02 approves the tenant-scoped opaque UUID only, and DEC-03/04 remain open. | 2026-11-23 |
| JR-082 | Freeze Asset primary identity interface | 09 | IN REVIEW | Python 3 Draft 2020-12 validator 4.26.0 accepted valid-asset and rejected invalid-asset, exit 0. DEC-02 settles the opaque UUID; reviewer approval, trusted external-key inventory and DEC-03 remain pending. | 2026-11-23 |
| JR-083 | Implement Asset primary identity owner | 09 | IN REVIEW | OpenJDK 21 compiled the asset record, exit 0. Disposable PostgreSQL 17.5 WASM accepted the exact V1–V5 SQL, exit 0. V5 preserves legacy IDs and labels, records scoped audit, and protects immutable keys. Internal Spring operations are default-disabled and public reads keep their existing projection. Native PostgreSQL 16 and Spring tests follow. | 2026-11-23 |
| JR-084 | Test Asset primary identity happy case | 09 | IN REVIEW | Guarded Maven 3.9.11 JUnit test exit 0 on Spring Boot 4.1.2, native PostgreSQL 16.16 and fresh Flyway V1–V5. Synthetic Billing asset retained tenant, UUID, external key and created time across alias and rename; exact readback and three audit types matched; repeated rename added no event. Public HTTP/independent acceptance pending. | 2026-11-23 |
| JR-085 | Test Asset primary identity failure case | 09 | IN REVIEW | Guarded Maven JUnit exit 0, 3/3 on PostgreSQL 16.16 and Flyway V1–V5. Duplicate key denied, concurrent same-tenant alias collision produced exactly one change, cross-tenant target denied with generic response, and each tenant can reuse the token. Database rejected key rewrite. Injected audit failure rolled back both alias and timestamp. No unsigned route was enabled. | 2026-11-23 |
| JR-086 | Inventory Asset owner and permissions inputs | 09 | DONE | GitHub contents returned HTTP 404 for AssetService.java and AssetController.java. V1 assets only have a principal owner, V2 has membership roles, V3 has ticket/membership audit, V5 adds identity audit and the public asset read is unchanged. No team directory, asset team transfer or ticket assignee found. DEC-03 and signed transfer/reassignment policy remain pending. | 2026-11-23 |
| JR-087 | Freeze Asset owner and permissions interface | 09 | IN REVIEW | Draft 2020-12 validation with jsonschema 4.26.0 accepted the complete owner tuple and rejected a null owner team, exit 0. Documented current and previous state, provisional fields, server-side checks and atomic history. Reviewer approval and signed ticket policy remain pending. | 2026-11-23 |
| JR-088 | Implement Asset owner and permissions owner | 09 | IN REVIEW | Maven compiled with OpenJDK 21 and ran 5/5, exit 0. Spring Boot started on native PostgreSQL 16.16 and applied Flyway V1–V6 on each disposable DB. Existing import replay, rollback and upload 401 regression passed. V6 adds a tenant-owned team directory, full tuples and append-only history. No new HTTP operation or ticket writes. Ownership-specific acceptance follows. | 2026-11-23 |
| JR-089 | Test Asset owner and permissions happy case | 09 | IN REVIEW | Maven JUnit on native PostgreSQL 16.16 and Flyway V1–V6 passed 4/4, exit 0. A synthetic administrator assigned and transferred an asset, read back all fields and verified exact previous/new tuple, actor and no duplicate audit on replay. Ticket state, asset and JudgeIt provenance and legacy principal were preserved. Signed ticket reassignment policy and corresponding acceptance remain open. | 2026-11-23 |
| JR-090 | Test Asset owner and permissions failure case | 09 | IN REVIEW | Maven JUnit 8/8, exit 0 on native PostgreSQL 16.16, Spring Boot 4.1.2 and Flyway V1–V6. Ordinary and revoked actors, foreign asset/team and disabled feature denied, HTTP PATCH 401, no data exposed or mutated. Composite FK and append-only history blocked direct invalid changes. Injected audit failure rolled back ownership and timestamp. Frontend 24/24, build/lint, schema and inherited regressions passed. Draft PR #5. READY WITH PROVISIONAL INTEGRATION for Session 10 once controller is saved. | 2026-11-23 |
| JR-091 | Inventory Asset-to-finding association inputs | 10 | DONE | At Phase 05 head 8b4833cf, V1 and V4, explicit in-memory mapping and source staging exist. The proposed domain link returned GitHub 404. DEC-02 approves core cardinality. DEC-03 and DEC-04 and a signed producer contract are pending. Source inventory only. | 2026-11-23 |
| JR-092 | Freeze Asset-to-finding association interface | 10 | IN REVIEW | Python Draft202012Validator with FormatChecker exited 0: valid readback accepted and empty sourceLogIds rejected with minItems. Draft local schema awaits reviewer and production binding approval. | 2026-11-23 |
| JR-093 | Implement Asset-to-finding association owner | 10 | IN REVIEW | Maven 3.9.11 test-compile succeeded with Java 21 source and target. JUnit Console 6.0.3 on native PostgreSQL 16.16 and Flyway V1–V7 passed 8/8 existing tests on two fresh databases. Corrected the schema to preserve valid empty log arrays and reject malformed log UUIDs. Reviewer and genuine binding evidence pending. | 2026-11-23 |
| JR-094 | Test Asset-to-finding association happy case | 10 | IN REVIEW | JUnit Console 6.0.3 on Spring Boot 4.1.2 and PostgreSQL 16.16 passed 9/9, exit 0. One original finding UUID produced exactly two reviewed links, each with the expected asset, ordered distinct evidence, original issuer/export, record digest, reviewer and saved timestamp. No tickets were written. Trusted producer and reviewer acceptance remain pending. | 2026-11-23 |
| JR-095 | Test Asset-to-finding association failure case | 10 | IN REVIEW | JUnit Console on native PostgreSQL 16.16 passed 10/10, exit 0. Exact import replay and re-review returned the original receipt. Conflicting reference, ordinary member, foreign asset and a foreign batch were denied. Composite FK and append-only trigger rejected direct invalid changes. Original audit and link count were unchanged. External binding and security review remain pending. | 2026-11-23 |
| JR-096 | Inventory Asset lifecycle and reidentity inputs | 10 | DONE | GitHub path check returned 404 for the proposed AssetMergeService. V1 locks ticket asset and source identity, V5 locks durable asset keys, V6 stores operational ownership status, and V7 stores reviewed provenance. No authoritative active-SLA database model or cross-asset approval exists. DEC-04 remains pending. | 2026-11-23 |
| JR-097 | Freeze Asset lifecycle and reidentity interface | 10 | IN REVIEW | Draft 2020-12 and FormatChecker accepted the retirement receipt and rejected merged status and destination asset data, exit 0. Local receipt is provisional pending role, lifecycle and reviewer approval. | 2026-11-23 |
| JR-098 | Implement Asset lifecycle and reidentity owner | 10 | IN REVIEW | Maven test-compile and JUnit Console passed 10/10, exit 0. Spring Boot 4.1.2 and PostgreSQL 16.16 applied Flyway V1–V8 to two fresh databases. Existing source import, ownership and association tests passed. Retirement-specific tests follow. Merge and replacement authority remains pending. | 2026-11-23 |
| JR-099 | Test Asset lifecycle and reidentity happy case | 10 | IN REVIEW | JUnit Console on PostgreSQL 16.16 passed 11/11, exit 0. Exact retirement replay preserved the first actor and timestamp. Original alias, ownership, two durable finding revisions, and TRIAGE and RESOLVED ticket links remained readable with unchanged source IDs, batch IDs and states. Approved reviewer workflow remains pending. | 2026-11-23 |
| JR-100 | Test Asset lifecycle and reidentity failure case | 10 | IN REVIEW | Maven test passed 13/13, exit 0, on Spring Boot 4.1.2, PostgreSQL 16.16 and Flyway V1–V8. Foreign and ordinary actors, retirement edits, new retired-asset associations and ticket reassignment were denied. A concurrent association and retirement completed consistently. The original open ticket and imported due date were unchanged. All 24 frontend tests passed, and build/lint and inherited regressions passed after restoring the legacy smoke harness. DEC-03, DEC-04 and Phase 05 acceptance remain open. | 2026-11-23 |
| JR-101 | Inventory Ticket identity and uniqueness inputs | 11 | DONE | Inventory existing ticket identity and persistence. V1/V4/V7/V8 and missing ticket owner verified at ca8280ba | 2026-11-24 |
| JR-102 | Freeze Ticket identity and uniqueness interface | 11 | IN REVIEW | Define internal ticket identity contract. Draft 2020-12 accepted created receipt and rejected null assignee | 2026-11-24 |
| JR-103 | Implement Ticket identity and uniqueness owner | 11 | IN REVIEW | Implement reviewed ticket creation and Flyway V9. Maven import regression 1/1 on PostgreSQL 16.16 | 2026-11-24 |
| JR-104 | Test Ticket identity and uniqueness happy case | 11 | IN REVIEW | Verify reviewed ticket creation. PostgreSQL, audit and authenticated HTTP 200 assertions passed | 2026-11-24 |
| JR-105 | Test Ticket identity and uniqueness failure case | 11 | IN REVIEW | Verify duplicate creation race and denial. PostgreSQL 2/2 including failure rollback | 2026-11-24 |
| JR-106 | Inventory State machine and assignments inputs | 11 | DONE | Inventory persisted states and legacy start action. Missing managed workflow verified | 2026-11-24 |
| JR-107 | Freeze State machine and assignments interface | 11 | IN REVIEW | Define internal assignee workflow. Two valid edge receipts and terminal shortcut rejection validated | 2026-11-24 |
| JR-108 | Implement State machine and assignments owner | 11 | IN REVIEW | Implement scoped assignee transitions and V10 audit. PostgreSQL and authenticated readback regressions 2/2 | 2026-11-24 |
| JR-109 | Test State machine and assignments happy case | 11 | IN REVIEW | Verify assigned owner starts work and submits a fix claim. PostgreSQL audit and HTTP 200 readbacks passed | 2026-11-24 |
| JR-110 | Test State machine and assignments failure case | 11 | IN REVIEW | Follow up with exact tested source. Maven 19/19, frontend 24/24 and V8–V10 upgrade verified locally | 2026-11-24 |
| JR-111 | Inventory Notes, artifacts and work log inputs | 12 | DONE | Inventory confirmed the existing read path and audit journal and missing work activity and attachment store. | 2026-11-24 |
| JR-112 | Freeze Notes, artifacts and work log interface | 12 | IN REVIEW | Two valid activity commands accepted and foreign reference rejected by the local schema. | 2026-11-24 |
| JR-113 | Implement Notes, artifacts and work log owner | 12 | IN REVIEW | Added internal activity, tenant-bound audit and bounded ordered reads. Java type and native PostgreSQL DDL verified. | 2026-11-24 |
| JR-114 | Test Notes, artifacts and work log happy case | 12 | IN REVIEW | Native PostgreSQL verified feed sequence, audit actor, timestamps and unchanged ticket state. | 2026-11-24 |
| JR-115 | Test Notes, artifacts and work log failure case | 12 | IN REVIEW | Native PostgreSQL rejected markup, orphan metadata and deletion, preserving the committed feed and audit. | 2026-11-24 |
| JR-116 | Inventory Concurrent edits and audit inputs | 12 | DONE | Verified all current ticket mutators, audit fields and the missing revision and request receipt. | 2026-11-24 |
| JR-117 | Freeze Concurrent edits and audit interface | 12 | IN REVIEW | Local contract accepted a numbered operation and rejected negative revision. Reviewer and permission approval pending. | 2026-11-24 |
| JR-118 | Implement Concurrent edits and audit owner | 12 | IN REVIEW | Added V12 revision guard and actor-bound idempotent audit receipts. Native V11 upgrade passed. | 2026-11-24 |
| JR-119 | Test Concurrent edits and audit happy case | 12 | IN REVIEW | Two native database requests produced one revision-1 state update and one zero-row conflict. | 2026-11-24 |
| JR-120 | Test Concurrent edits and audit failure case | 12 | IN REVIEW | 24/24 real backend tests, V10 upgrade, frontend 24/24 and local regressions passed. Phase 06 review gates remain open. | 2026-11-24 |
| JR-121 | Inventory Imported SLA provenance inputs | 13 | DONE | Pinned Phase 06 tree at c748bacb. TaskParser accepts nullable dueAt in whole-second UTC; JdbcImportBatchRepository stores due_at and the database supplies received_at. V4 records and V9 reviewed links are append-only. TicketCreationService binds the exact source row; no SlaRecord, policy version/source event fields or ticket SLA reader exist in this tree. | 2026-11-25 |
| JR-122 | Freeze Imported SLA provenance interface | 13 | IN REVIEW | Draft 2020-12 accepted the complete v1 fixture and rejected a task missing its UTC timezone. `python scripts/check_session13_contracts.py` exited 0 after correcting an initial fixture-schema mismatch, where sourceEventAt referenced the nullable dueAt branch. | 2026-11-25 |
| JR-123 | Implement Imported SLA provenance owner | 13 | IN REVIEW | Added additive Flyway V13, v1 parsing and persistence, and a default-disabled internal administrator ticket-provenance reader using the exact tenant/issuer/batch/finding/asset binding. The existing journal trigger protects new fields from rewrites. v0 record digests are unchanged. Applied V1–V12 files are untouched. | 2026-11-25 |
| JR-124 | Test Imported SLA provenance happy case | 13 | IN REVIEW | Spring Boot 4.1.2 and JUnit Console 6.0.3: `--select-method io.muzoo.ssc.patchit.AssetManagementDatabaseTest#preservesExactTicketSlaAndServerReceiptAcrossReplay` 1/1, exit 0. PostgreSQL 16.16 applied Flyway V1–V13. The valid session-13 fixture matched due instant 2026-12-01T00:00:00Z, source event, opaque policy and identity; the server receipt agreed with the journal and stayed fixed across replay. One ticket-created audit survived and the second ticket retained an unknown deadline. Authenticated HTTP GET still returned 200 with the existing tenant-scoped ticket fields. | 2026-11-25 |
| JR-125 | Test Imported SLA provenance failure case | 13 | NOT STARTED | — | — |
| JR-126 | Inventory Server clock and pause semantics inputs | 13 | NOT STARTED | — | — |
| JR-127 | Freeze Server clock and pause semantics interface | 13 | NOT STARTED | — | — |
| JR-128 | Implement Server clock and pause semantics owner | 13 | NOT STARTED | — | — |
| JR-129 | Test Server clock and pause semantics happy case | 13 | NOT STARTED | — | — |
| JR-130 | Test Server clock and pause semantics failure case | 13 | NOT STARTED | — | — |
| JR-131 | Inventory Escalation and notifications inputs | 14 | NOT STARTED | — | — |
| JR-132 | Freeze Escalation and notifications interface | 14 | NOT STARTED | — | — |
| JR-133 | Implement Escalation and notifications owner | 14 | NOT STARTED | — | — |
| JR-134 | Test Escalation and notifications happy case | 14 | NOT STARTED | — | — |
| JR-135 | Test Escalation and notifications failure case | 14 | NOT STARTED | — | — |
| JR-136 | Inventory Breach history and reporting inputs | 14 | NOT STARTED | — | — |
| JR-137 | Freeze Breach history and reporting interface | 14 | NOT STARTED | — | — |
| JR-138 | Implement Breach history and reporting owner | 14 | NOT STARTED | — | — |
| JR-139 | Test Breach history and reporting happy case | 14 | NOT STARTED | — | — |
| JR-140 | Test Breach history and reporting failure case | 14 | NOT STARTED | — | — |
| JR-141 | Inventory Fix submission and retest request inputs | 15 | NOT STARTED | — | — |
| JR-142 | Freeze Fix submission and retest request interface | 15 | NOT STARTED | — | — |
| JR-143 | Implement Fix submission and retest request owner | 15 | NOT STARTED | — | — |
| JR-144 | Test Fix submission and retest request happy case | 15 | NOT STARTED | — | — |
| JR-145 | Test Fix submission and retest request failure case | 15 | NOT STARTED | — | — |
| JR-146 | Inventory Independent validation record inputs | 15 | NOT STARTED | — | — |
| JR-147 | Freeze Independent validation record interface | 15 | NOT STARTED | — | — |
| JR-148 | Implement Independent validation record owner | 15 | NOT STARTED | — | — |
| JR-149 | Test Independent validation record happy case | 15 | NOT STARTED | — | — |
| JR-150 | Test Independent validation record failure case | 15 | NOT STARTED | — | — |
| JR-151 | Inventory Reopen and recurrence inputs | 16 | NOT STARTED | — | — |
| JR-152 | Freeze Reopen and recurrence interface | 16 | NOT STARTED | — | — |
| JR-153 | Implement Reopen and recurrence owner | 16 | NOT STARTED | — | — |
| JR-154 | Test Reopen and recurrence happy case | 16 | NOT STARTED | — | — |
| JR-155 | Test Reopen and recurrence failure case | 16 | NOT STARTED | — | — |
| JR-156 | Inventory Risk exception with expiry inputs | 16 | NOT STARTED | — | — |
| JR-157 | Freeze Risk exception with expiry interface | 16 | NOT STARTED | — | — |
| JR-158 | Implement Risk exception with expiry owner | 16 | NOT STARTED | — | — |
| JR-159 | Test Risk exception with expiry happy case | 16 | NOT STARTED | — | — |
| JR-160 | Test Risk exception with expiry failure case | 16 | NOT STARTED | — | — |
| JR-161 | Inventory Ticket Kanban board inputs | 17 | NOT STARTED | — | — |
| JR-162 | Freeze Ticket Kanban board interface | 17 | NOT STARTED | — | — |
| JR-163 | Implement Ticket Kanban board owner | 17 | NOT STARTED | — | — |
| JR-164 | Test Ticket Kanban board happy case | 17 | NOT STARTED | — | — |
| JR-165 | Test Ticket Kanban board failure case | 17 | NOT STARTED | — | — |
| JR-166 | Inventory Ticket detail and audit inputs | 17 | NOT STARTED | — | — |
| JR-167 | Freeze Ticket detail and audit interface | 17 | NOT STARTED | — | — |
| JR-168 | Implement Ticket detail and audit owner | 17 | NOT STARTED | — | — |
| JR-169 | Test Ticket detail and audit happy case | 17 | NOT STARTED | — | — |
| JR-170 | Test Ticket detail and audit failure case | 17 | NOT STARTED | — | — |
| JR-171 | Inventory Asset inventory and ownership view inputs | 18 | NOT STARTED | — | — |
| JR-172 | Freeze Asset inventory and ownership view interface | 18 | NOT STARTED | — | — |
| JR-173 | Implement Asset inventory and ownership view owner | 18 | NOT STARTED | — | — |
| JR-174 | Test Asset inventory and ownership view happy case | 18 | NOT STARTED | — | — |
| JR-175 | Test Asset inventory and ownership view failure case | 18 | NOT STARTED | — | — |
| JR-176 | Inventory Search, filters and accessibility inputs | 18 | NOT STARTED | — | — |
| JR-177 | Freeze Search, filters and accessibility interface | 18 | NOT STARTED | — | — |
| JR-178 | Implement Search, filters and accessibility owner | 18 | NOT STARTED | — | — |
| JR-179 | Test Search, filters and accessibility happy case | 18 | NOT STARTED | — | — |
| JR-180 | Test Search, filters and accessibility failure case | 18 | NOT STARTED | — | — |
| JR-181 | Inventory Metric population and windows inputs | 19 | NOT STARTED | — | — |
| JR-182 | Freeze Metric population and windows interface | 19 | NOT STARTED | — | — |
| JR-183 | Implement Metric population and windows owner | 19 | NOT STARTED | — | — |
| JR-184 | Test Metric population and windows happy case | 19 | NOT STARTED | — | — |
| JR-185 | Test Metric population and windows failure case | 19 | NOT STARTED | — | — |
| JR-186 | Inventory Aggregation service and metrics fixtures inputs | 19 | NOT STARTED | — | — |
| JR-187 | Freeze Aggregation service and metrics fixtures interface | 19 | NOT STARTED | — | — |
| JR-188 | Implement Aggregation service and metrics fixtures owner | 19 | NOT STARTED | — | — |
| JR-189 | Test Aggregation service and metrics fixtures happy case | 19 | NOT STARTED | — | — |
| JR-190 | Test Aggregation service and metrics fixtures failure case | 19 | NOT STARTED | — | — |
| JR-191 | Inventory Versioned posture export producer inputs | 20 | NOT STARTED | — | — |
| JR-192 | Freeze Versioned posture export producer interface | 20 | NOT STARTED | — | — |
| JR-193 | Implement Versioned posture export producer owner | 20 | NOT STARTED | — | — |
| JR-194 | Test Versioned posture export producer happy case | 20 | NOT STARTED | — | — |
| JR-195 | Test Versioned posture export producer failure case | 20 | NOT STARTED | — | — |
| JR-196 | Inventory GaugeIt consumer compatibility inputs | 20 | NOT STARTED | — | — |
| JR-197 | Freeze GaugeIt consumer compatibility interface | 20 | NOT STARTED | — | — |
| JR-198 | Implement GaugeIt consumer compatibility owner | 20 | NOT STARTED | — | — |
| JR-199 | Test GaugeIt consumer compatibility happy case | 20 | NOT STARTED | — | — |
| JR-200 | Test GaugeIt consumer compatibility failure case | 20 | NOT STARTED | — | — |
| JR-201 | Inventory Import and authorization threat tests inputs | 21 | NOT STARTED | — | — |
| JR-202 | Freeze Import and authorization threat tests interface | 21 | NOT STARTED | — | — |
| JR-203 | Implement Import and authorization threat tests owner | 21 | NOT STARTED | — | — |
| JR-204 | Test Import and authorization threat tests happy case | 21 | NOT STARTED | — | — |
| JR-205 | Test Import and authorization threat tests failure case | 21 | NOT STARTED | — | — |
| JR-206 | Inventory Persistence and backup recovery inputs | 21 | NOT STARTED | — | — |
| JR-207 | Freeze Persistence and backup recovery interface | 21 | NOT STARTED | — | — |
| JR-208 | Implement Persistence and backup recovery owner | 21 | NOT STARTED | — | — |
| JR-209 | Test Persistence and backup recovery happy case | 21 | NOT STARTED | — | — |
| JR-210 | Test Persistence and backup recovery failure case | 21 | NOT STARTED | — | — |
| JR-211 | Inventory CI and dependency supply chain inputs | 22 | NOT STARTED | — | — |
| JR-212 | Freeze CI and dependency supply chain interface | 22 | NOT STARTED | — | — |
| JR-213 | Implement CI and dependency supply chain owner | 22 | NOT STARTED | — | — |
| JR-214 | Test CI and dependency supply chain happy case | 22 | NOT STARTED | — | — |
| JR-215 | Test CI and dependency supply chain failure case | 22 | NOT STARTED | — | — |
| JR-216 | Inventory Observability and accessibility inputs | 22 | NOT STARTED | — | — |
| JR-217 | Freeze Observability and accessibility interface | 22 | NOT STARTED | — | — |
| JR-218 | Implement Observability and accessibility owner | 22 | NOT STARTED | — | — |
| JR-219 | Test Observability and accessibility happy case | 22 | NOT STARTED | — | — |
| JR-220 | Test Observability and accessibility failure case | 22 | NOT STARTED | — | — |
| JR-221 | Inventory JudgeIt → PatchIt actual sample inputs | 23 | NOT STARTED | — | — |
| JR-222 | Freeze JudgeIt → PatchIt actual sample interface | 23 | NOT STARTED | — | — |
| JR-223 | Implement JudgeIt → PatchIt actual sample owner | 23 | NOT STARTED | — | — |
| JR-224 | Test JudgeIt → PatchIt actual sample happy case | 23 | NOT STARTED | — | — |
| JR-225 | Test JudgeIt → PatchIt actual sample failure case | 23 | NOT STARTED | — | — |
| JR-226 | Inventory PatchIt → GaugeIt actual sample inputs | 23 | NOT STARTED | — | — |
| JR-227 | Freeze PatchIt → GaugeIt actual sample interface | 23 | NOT STARTED | — | — |
| JR-228 | Implement PatchIt → GaugeIt actual sample owner | 23 | NOT STARTED | — | — |
| JR-229 | Test PatchIt → GaugeIt actual sample happy case | 23 | NOT STARTED | — | — |
| JR-230 | Test PatchIt → GaugeIt actual sample failure case | 23 | NOT STARTED | — | — |
| JR-231 | Inventory Performance, security and release CI inputs | 24 | NOT STARTED | — | — |
| JR-232 | Freeze Performance, security and release CI interface | 24 | NOT STARTED | — | — |
| JR-233 | Implement Performance, security and release CI owner | 24 | NOT STARTED | — | — |
| JR-234 | Test Performance, security and release CI happy case | 24 | NOT STARTED | — | — |
| JR-235 | Test Performance, security and release CI failure case | 24 | NOT STARTED | — | — |
| JR-236 | Inventory Evidence handoff and rollback inputs | 24 | NOT STARTED | — | — |
| JR-237 | Freeze Evidence handoff and rollback interface | 24 | NOT STARTED | — | — |
| JR-238 | Implement Evidence handoff and rollback owner | 24 | NOT STARTED | — | — |
| JR-239 | Test Evidence handoff and rollback happy case | 24 | NOT STARTED | — | — |
| JR-240 | Test Evidence handoff and rollback failure case | 24 | NOT STARTED | — | — |
