# Session 01 local contract and domain test evidence (synthetic)

**Tested date:** 2026-11-06. **Environment:** OpenJDK 21.0.12.1, `javac --release 21`, Python 3.13 with installed Python `jsonschema`. **Source revision:** tested local mirror; Git blob content hashes of the core, adapter, tests and runner verified equal to pushed Phase 01 GitHub source at JR-010 SHA `771009fcad99b6a30fe66c0413d9d2d28725bb05`. **Not a production or real producer test.**

## Executed commands

1. `sh scripts/test_domain.sh` from provisional module root: exit **0**. It executes `javac --release 21 -d .build backend/src/main/java/io/muzoo/ssc/patchit/domain/*.java backend/src/test/java/io/muzoo/ssc/patchit/domain/*.java`, then `java -ea -cp .build io.muzoo.ssc.patchit.domain.RemediationCoreTest contracts/fixtures`, then `python3 scripts/check_contract_fixtures.py`.
2. Java output: **PASS 1047 assertions** across positive, failure, atomic rollback, tenant isolation, strict JSON handling, 40 concurrent import calls with 8 threads released together, and 1,000 malformed string attempts.
3. JSON Schema Draft202012Validator: `valid-two-assets.json` PASS; `invalid-direct-plogit.json` REJECT (1 schema error); `invalid-no-assets.json` REJECT (1); `invalid-unknown-field.json` REJECT (1). Python exit **0**. These are synthetic fixtures created by PatchIt, not real JudgeIt exports.
4. GitHub GET file blob SHA checks: core `028b78dfb14f531981f71ffa712b1f4e00ba6003`, adapter `6a98809afb723be88e42d7c394aa2b1a7310302e`, Java test `a46c1f0a5c4a68e1ebdc9774046010db43139b80`, Python schema runner `7090233abdfddb7c98e8dafd96c3f87161101e8b`, shell runner `ff7fac609fbc775b2030791216f2422819d4b3f4`; each matches the locally executed source.
5. GitHub compare `main...work/patchit-phase-01` and GitHub PR/CI status reads: no PR or merge, and no reported CI statuses. **No CI success** inferred.

## Scenario assertions and limits

| Test | Expected | Observed local result |
|---|---|---|
| Two tenant-A assets same hostname, same F1 | Two tickets with different local IDs | PASS |
| Identical import | Same IDs, no duplicate audit | PASS |
| New exportId, same finding+assets | Same tickets | PASS |
| Source log UUID, CVSS and severity | Preserved unchanged | PASS |
| Malicious score/source change | Error before any mutation | PASS |
| Claimed direct PLogIt source | Rejected | PASS |
| Namespace changed in uploaded JSON | Rejected against configured expected issuer | PASS |
| Unknown schema version/extra field/duplicate key | Rejected | PASS |
| Uploaded tenant differs from trusted Actor | Rejected | PASS |
| Cross-tenant asset UUID or read | Rejected / data isolated | PASS |
| Hostname alias or reused IP without approved asset ID | No auto-match | PASS via unknown-asset rejection; no DNS/IP resolver exists |
| Duplicate mapping in a batch | Rejected atomically | PASS |
| Multi-record batch with later invalid asset | No partial finding or ticket | PASS |
| 40 imports, eight synchronized starters | One ticket identity set, no duplicate ticket audit | PASS within one JVM only |
| 1,000 malformed strings | No acceptance or hang | PASS |

## Outside test scope

No Spring Boot or HTTP controller, authentication/session/CSRF, Flyway migration, PostgreSQL and durable audit, SQL unique constraint, cross-process or multi-node concurrency, browser, real JudgeIt export, real GaugeIt import, remediation verification or risk acceptance workflow. Do not describe the system as deployed or fully integrated. Domain `Actor` must be supplied by a future trusted server authentication boundary. The provisional JSON file's `sourceApp`/tenant IDs do not authenticate it.

**Roll back:** Revert the phase-branch code+docs commits. No database or production state changed.

**Next acceptance:** When foundation/auth/DB are available, run producer-verified fixture contract tests, real HTTP tenant auth/negative tests, PostgreSQL uniqueness/rollback under multi-instance concurrent imports, persistent audit checks and an end-to-end one-way JSON handoff. Remain within Session 01 boundary for this work record.
