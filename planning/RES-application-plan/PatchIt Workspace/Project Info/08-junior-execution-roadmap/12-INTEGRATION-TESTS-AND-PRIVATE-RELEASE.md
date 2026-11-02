# Phase 12 — Integration tests and private release

**Prerequisites:** Phase 11 accepted. **Exit gate:** Only a verified real round-trip and recoverable release can close JR-240.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-221 — Inventory JudgeIt → PatchIt actual sample inputs

- **Where:** `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-222 — Freeze JudgeIt → PatchIt actual sample interface

- **Where:** `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Use real producer JSON and preserve source finding/log UUID, tenant namespace and dueAt. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-223 — Implement JudgeIt → PatchIt actual sample owner

- **Where:** `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-224 — Test JudgeIt → PatchIt actual sample happy case

- **Where:** `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Import sample, create correct asset tickets and re-import without duplicates. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-225 — Test JudgeIt → PatchIt actual sample failure case

- **Where:** `JudgeIt signed producer fixture and backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Invalid version, source mismatch, malicious payload and cross-tenant attempt rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-226 — Inventory PatchIt → GaugeIt actual sample inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-227 — Freeze PatchIt → GaugeIt actual sample interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Export actual computed posture metrics and test real downstream parser, including data freshness. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-228 — Implement PatchIt → GaugeIt actual sample owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-229 — Test PatchIt → GaugeIt actual sample happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: GaugeIt receives accurate values with same window/denominator and source snapshotId. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-230 — Test PatchIt → GaugeIt actual sample failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and GaugeIt snapshot importer` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate/overlapping windows and stale snapshot produce visible warning or rejection. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-231 — Inventory Performance, security and release CI inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-232 — Freeze Performance, security and release CI interface

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Load, recover, auth/CSRF, migrations, server tests, browser tests and scanners all pass same SHA. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-233 — Implement Performance, security and release CI owner

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-234 — Test Performance, security and release CI happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Run synthetic large import/retest board with bounded memory and all policy gates. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-235 — Test Performance, security and release CI failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/test, frontend tests and .github/workflows/ci.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Concurrent transitions, queue flood or missing deployment secret block promotion. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-236 — Inventory Evidence handoff and rollback inputs

- **Where:** `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-237 — Freeze Evidence handoff and rollback interface

- **Where:** `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Release records reviewed scope, tests, exact schema and version, provenance, backups, rollbacks and unresolved risks. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-238 — Implement Evidence handoff and rollback owner

- **Where:** `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-239 — Test Evidence handoff and rollback happy case

- **Where:** `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Another developer rebuilds from clean checkout and identifies last accepted JR and next task. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

### JR-240 — Test Evidence handoff and rollback failure case

- **Where:** `PatchIt Workspace/Project Info/HANDOFF.md and PROGRESS-TRACKER.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing production confirmation, import proof or signed risk policy remains BLOCKED. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A planned GaugeIt snapshot or a green code build is not real suite interoperability.

## Phase exit check

Only a verified real round-trip and recoverable release can close JR-240. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
