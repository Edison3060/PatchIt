# Phase 10 — Posture aggregation and GaugeIt export

**Prerequisites:** Phase 09 accepted. **Exit gate:** Define exact metrics, time windows, denominators and idempotent offline export.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-181 — Inventory Metric population and windows inputs

- **Where:** `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-182 — Freeze Metric population and windows interface

- **Where:** `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Define tenant, UTC period, asset denominator, eligible records, exclusions, source cutoff and freshness. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-183 — Implement Metric population and windows owner

- **Where:** `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-184 — Test Metric population and windows happy case

- **Where:** `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Owner signs inclusion logic for counts, MTTR, breached SLA and risk accepted status. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-185 — Test Metric population and windows failure case

- **Where:** `proposed PatchIt/contracts/posture-metrics.schema.json and reporting decision register` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Zero denominator or overlapping window cannot be silently divided or double-counted. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-186 — Inventory Aggregation service and metrics fixtures inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-187 — Freeze Aggregation service and metrics fixtures interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Compute open/closed/reopened tickets, MTTR method, asset exposure and severity breakdown from canonical ledger. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-188 — Implement Aggregation service and metrics fixtures owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-189 — Test Aggregation service and metrics fixtures happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Small synthetic timeline yields independently hand-checked counts and MTTR. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-190 — Test Aggregation service and metrics fixtures failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureAggregationService.java and test fixtures` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate import, paused SLA and re-opened ticket handled per signed methodology. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-191 — Inventory Versioned posture export producer inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-192 — Freeze Versioned posture export producer interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Emit schemaVersion, snapshotId, tenant, period, cutoff, denominator, methodology, summary and provenance. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-193 — Implement Versioned posture export producer owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-194 — Test Versioned posture export producer happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Export serialized JSON validates 2020-12 schema and is stable on retry. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-195 — Test Versioned posture export producer failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/PostureExportService.java and web/PostureExportController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Unknown metric enum, empty period and inconsistent count totals rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-196 — Inventory GaugeIt consumer compatibility inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-197 — Freeze GaugeIt consumer compatibility interface

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: GaugeIt parses exactly the PatchIt-owned schema and reconciles duplicate/overlap snapshot IDs. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-198 — Implement GaugeIt consumer compatibility owner

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-199 — Test GaugeIt consumer compatibility happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Round-trip producer fixture to GaugeIt preserves period, values, exclusions and freshness. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

### JR-200 — Test GaugeIt consumer compatibility failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/contracts/fixtures and GaugeIt import contract tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate/overlap and wrong tenant snapshot cannot inflate dashboard trends. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not label incomplete counts as risk improvement or report compliance certification.

## Phase exit check

Define exact metrics, time windows, denominators and idempotent offline export. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
