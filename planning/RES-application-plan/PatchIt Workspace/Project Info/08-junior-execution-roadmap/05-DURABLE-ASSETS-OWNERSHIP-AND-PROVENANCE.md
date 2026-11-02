# Phase 05 — Durable assets, ownership and provenance

**Prerequisites:** Phase 04 accepted. **Exit gate:** Establish stable asset identity distinct from engagement-specific host strings.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-081 — Inventory Asset primary identity inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-082 — Freeze Asset primary identity interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Tenant-scoped asset UUID with approved immutable external asset key, aliases, environment and timestamps. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-083 — Implement Asset primary identity owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-084 — Test Asset primary identity happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Create asset, add alias and retrieve stable UUID after rename. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-085 — Test Asset primary identity failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Asset.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate immutable asset key, alias collision and cross-tenant reference rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-086 — Inventory Asset owner and permissions inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-087 — Freeze Asset owner and permissions interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Track current owner team, classification, status and authorized change history. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-088 — Implement Asset owner and permissions owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-089 — Test Asset owner and permissions happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Admin transfers ownership and ticket reassignment follows signed policy. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-090 — Test Asset owner and permissions failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetService.java and web/AssetController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Ordinary user cannot steal asset ownership or edit other tenant asset. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-091 — Inventory Asset-to-finding association inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-092 — Freeze Asset-to-finding association interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Preserve sourceFindingId and sourceLogIds per affected asset and their import revision. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-093 — Implement Asset-to-finding association owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-094 — Test Asset-to-finding association happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: One imported finding affecting two assets creates exact approved two associations. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-095 — Test Asset-to-finding association failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/AssetFindingLink.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Repeated import does not duplicate links or misattribute evidence. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-096 — Inventory Asset lifecycle and reidentity inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-097 — Freeze Asset lifecycle and reidentity interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Retired/replaced/merged assets retain history, explicit alias decisions and link provenance. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-098 — Implement Asset lifecycle and reidentity owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-099 — Test Asset lifecycle and reidentity happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Reviewer retires old asset and traces open/closed tickets afterward. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

### JR-100 — Test Asset lifecycle and reidentity failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/AssetMergeService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Merge of unrelated assets or dangling active SLA requires safe denial. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** An IP address or display label alone is not a globally unique production asset.

## Phase exit check

Establish stable asset identity distinct from engagement-specific host strings. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
