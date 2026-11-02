# Phase 04 — JudgeIt producer import and idempotency

**Prerequisites:** Phase 03 accepted. **Exit gate:** Consume only an approved JudgeIt producer format and preserve all incoming evidence references.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-061 — Inventory JSON Schema and fixtures inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-062 — Freeze JSON Schema and fixtures interface

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: JudgeIt owns schemaVersion, exportId, sourceFindingId, sourceLogIds, assetRef, CVSS vector and dueAt. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-063 — Implement JSON Schema and fixtures owner

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-064 — Test JSON Schema and fixtures happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Parse real producer-generated valid fixture under signed version. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-065 — Test JSON Schema and fixtures failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/remediation-tasks.schema.json and backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Invalid vector, unsupported version, malformed UTC and oversized array fail closed. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-066 — Inventory Atomic source import journal inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-067 — Freeze Atomic source import journal interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Track tenant + producer + exportId + record identity/content hash with batch result and immutable source payload. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-068 — Implement Atomic source import journal owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-069 — Test Atomic source import journal happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Two imports of identical file yield one set of imported source records and stable audit. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-070 — Test Atomic source import journal failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java and repository/ImportBatchRepository.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Conflicting changed exportId or mid-batch DB error cannot create partial tickets. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-071 — Inventory Finding-to-asset mapping inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-072 — Freeze Finding-to-asset mapping interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Map incoming asset references to stable tenant asset IDs, flag unresolved identity for human review. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-073 — Implement Finding-to-asset mapping owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-074 — Test Finding-to-asset mapping happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Known asset maps deterministically; unmatched asset is visible in queue without losing finding. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-075 — Test Finding-to-asset mapping failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMatchService.java and domain/ImportedFinding.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate hostname, shared IP and cross-tenant asset cannot auto-map incorrectly. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-076 — Inventory Import review and error UI inputs

- **Where:** `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-077 — Freeze Import review and error UI interface

- **Where:** `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Authorized operator reviews accepted/skipped/conflict counts and source evidence provenance. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-078 — Implement Import review and error UI owner

- **Where:** `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-079 — Test Import review and error UI happy case

- **Where:** `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Upload signed fixture and confirm exact ticket candidates and imported batch audit. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

### JR-080 — Test Import review and error UI failure case

- **Where:** `proposed frontend/src/pages/Imports.tsx and backend/src/main/java/io/muzoo/ssc/patchit/web/ImportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Partial schema invalidity produces actionable redacted error, not success banner. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never silently convert an unknown schema version or create duplicate tickets on a repeat import.

## Phase exit check

Consume only an approved JudgeIt producer format and preserve all incoming evidence references. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
