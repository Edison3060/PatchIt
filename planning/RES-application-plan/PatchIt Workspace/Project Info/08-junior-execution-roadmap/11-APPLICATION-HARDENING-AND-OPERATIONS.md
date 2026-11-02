# Phase 11 — Application hardening and operations

**Prerequisites:** Phase 10 accepted. **Exit gate:** Prove secure import, persistence, audit, accessibility and recoverability.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-201 — Inventory Import and authorization threat tests inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-202 — Freeze Import and authorization threat tests interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Cover tenant BOLA, CSRF, upload caps, malicious filenames, rate limit and privilege changes. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-203 — Implement Import and authorization threat tests owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-204 — Test Import and authorization threat tests happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Run real HTTP authorization matrix across imported evidence, tickets and export. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-205 — Test Import and authorization threat tests failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/web, security and backend/src/test integration` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Cross-tenant file, forged verifier and malformed JSON cannot change state. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-206 — Inventory Persistence and backup recovery inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-207 — Freeze Persistence and backup recovery interface

- **Where:** `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Document safe backup of DB/evidence and rehearse migrations, restores, rollbacks with opaque credentials. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-208 — Implement Persistence and backup recovery owner

- **Where:** `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-209 — Test Persistence and backup recovery happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Restore synthetic ticket, asset, SLA/retest audit and media after isolated crash. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-210 — Test Persistence and backup recovery failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/docs/operations and Flyway/restore tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Lost evidence, schema mismatch and stale restore detected and flagged. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-211 — Inventory CI and dependency supply chain inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-212 — Freeze CI and dependency supply chain interface

- **Where:** `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Full SHA-pinned actions, Semgrep, Trivy CLI, Maven tests, npm lint/build/tests and pinned supported images. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-213 — Implement CI and dependency supply chain owner

- **Where:** `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-214 — Test CI and dependency supply chain happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: All mandatory jobs run and produce artifact SHA with known tool versions. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-215 — Test CI and dependency supply chain failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/.github/workflows/ci.yml, pom.xml, frontend/package-lock.json and Dockerfiles` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Scanner or test failure blocks merge; no unsafe suppression. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-216 — Inventory Observability and accessibility inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-217 — Freeze Observability and accessibility interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Bounded logs, metrics, alert thresholds, responsive keyboard and screenreader checks cover full workflow. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-218 — Implement Observability and accessibility owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-219 — Test Observability and accessibility happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Reproduce production-like request and locate redacted trace, mobile UI and denial message. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

### JR-220 — Test Observability and accessibility failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TelemetryService.java and frontend/src/e2e` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Secret/evidence leak in log or inaccessible risk acceptance control blocks gate. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A scan without HTTP regression or restore proof is not production hardening.

## Phase exit check

Prove secure import, persistence, audit, accessibility and recoverability. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
