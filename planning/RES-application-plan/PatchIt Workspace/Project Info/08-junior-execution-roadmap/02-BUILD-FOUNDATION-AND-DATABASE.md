# Phase 02 — Build foundation and database

**Prerequisites:** Phase 01 accepted. **Exit gate:** Establish versioned independently runnable backend, frontend and data store.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-021 — Inventory Backend scaffold and health inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-022 — Freeze Backend scaffold and health interface

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Choose supported Java/Spring Boot baseline; package io.muzoo.ssc.patchit; fail startup on missing required secrets. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-023 — Implement Backend scaffold and health owner

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-024 — Test Backend scaffold and health happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: mvn test boots application and health endpoint identifies ready service in isolated env. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-025 — Test Backend scaffold and health failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/pom.xml and backend/src/main/java/io/muzoo/ssc/patchit/PatchItApplication.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Incompatible JDK or misconfigured DB fails without creating phantom healthy status. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-026 — Inventory Database migration baseline inputs

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-027 — Freeze Database migration baseline interface

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Use PatchIt-only PostgreSQL schema with Flyway versioning, FK and uniqueness for tenants/assets/tickets. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-028 — Implement Database migration baseline owner

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-029 — Test Database migration baseline happy case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Fresh DB migrates once; seeded import batch survives subsequent migration. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-030 — Test Database migration baseline failure case

- **Where:** `proposed PatchIt Workspace/PatchIt/backend/src/main/resources/db/migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Conflicting migration or duplicate source identity rolls back. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-031 — Inventory Source and domain DTO contracts inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-032 — Freeze Source and domain DTO contracts interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Explicit tenant, Asset, Ticket, ImportBatch, Verification, SLAEvent and PostureSnapshot IDs. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-033 — Implement Source and domain DTO contracts owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-034 — Test Source and domain DTO contracts happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: DTO roundtrip and DB constraints preserve source finding UUID separately from local ticket UUID. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-035 — Test Source and domain DTO contracts failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain, repository and web/dto` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing mandatory asset owner and invalid foreign tenant ID rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-036 — Inventory Frontend skeleton and local stack inputs

- **Where:** `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-037 — Freeze Frontend skeleton and local stack interface

- **Where:** `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: React/Vite candidate stack, CSS tokens, typed API client and dev Compose are configured only after approval. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-038 — Implement Frontend skeleton and local stack owner

- **Where:** `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-039 — Test Frontend skeleton and local stack happy case

- **Where:** `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Frontend lint/build/tests and backend health/browser shell pass from clean checkout. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

### JR-040 — Test Frontend skeleton and local stack failure case

- **Where:** `proposed frontend/src/App.tsx and PatchIt Workspace/PatchIt/docker-compose.yml` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing env and inaccessible API show error, no fake dashboard data. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** A Docker Compose template is not an implemented Spring Boot application.

## Phase exit check

Establish versioned independently runnable backend, frontend and data store. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
