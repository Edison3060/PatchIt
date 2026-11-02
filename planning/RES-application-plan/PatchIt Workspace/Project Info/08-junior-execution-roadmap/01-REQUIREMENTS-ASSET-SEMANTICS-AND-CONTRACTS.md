# Phase 01 — Requirements, asset semantics and contracts

**Prerequisites:** Read RES suite docs and current PatchIt inventory. **Exit gate:** Lock boundaries, entity identities, risk acceptance and producer/consumer contracts before migration design.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-001 — Inventory Remediation app ownership inputs

- **Where:** `Suite - Master Spec.md and PatchIt - Product Spec.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `Suite - Master Spec.md and PatchIt - Product Spec.md`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-002 — Freeze Remediation app ownership interface

- **Where:** `Suite - Master Spec.md and PatchIt - Product Spec.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: PatchIt owns asset-centric remediation, ticket status, retest and risk acceptance; JudgeIt owns scoring. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-003 — Implement Remediation app ownership owner

- **Where:** `Suite - Master Spec.md and PatchIt - Product Spec.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `Suite - Master Spec.md and PatchIt - Product Spec.md`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-004 — Test Remediation app ownership happy case

- **Where:** `Suite - Master Spec.md and PatchIt - Product Spec.md` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Owner signs scope matrix separating captures/findings/tickets/posture measurements. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-005 — Test Remediation app ownership failure case

- **Where:** `Suite - Master Spec.md and PatchIt - Product Spec.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Proposed PatchIt CVSS rescoring or direct PLogIt access is rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-006 — Inventory Asset and ticket cardinality inputs

- **Where:** `Suite - To Be Scoped.md and PatchIt - Planning Questions.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `Suite - To Be Scoped.md and PatchIt - Planning Questions.md`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-007 — Freeze Asset and ticket cardinality interface

- **Where:** `Suite - To Be Scoped.md and PatchIt - Planning Questions.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Choose durable tenant asset key and policy for finding×asset ticket materialization. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-008 — Implement Asset and ticket cardinality owner

- **Where:** `Suite - To Be Scoped.md and PatchIt - Planning Questions.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `Suite - To Be Scoped.md and PatchIt - Planning Questions.md`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-009 — Test Asset and ticket cardinality happy case

- **Where:** `Suite - To Be Scoped.md and PatchIt - Planning Questions.md` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Approved example shows finding affecting two assets and expected stable ticket identities. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-010 — Test Asset and ticket cardinality failure case

- **Where:** `Suite - To Be Scoped.md and PatchIt - Planning Questions.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Ambiguous hostname/reused IP or same finding across tenants cannot silently merge. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-011 — Inventory SLA and verification policy inputs

- **Where:** `PatchIt - Product Spec.md and approved governance register` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `PatchIt - Product Spec.md and approved governance register`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-012 — Freeze SLA and verification policy interface

- **Where:** `PatchIt - Product Spec.md and approved governance register` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Define dueAt source, pause/reopen clock, verification authority, risk acceptance and expiry. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-013 — Implement SLA and verification policy owner

- **Where:** `PatchIt - Product Spec.md and approved governance register` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `PatchIt - Product Spec.md and approved governance register`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-014 — Test SLA and verification policy happy case

- **Where:** `PatchIt - Product Spec.md and approved governance register` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Signed policy includes timestamp examples, who can close ticket, and permitted pause reasons. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-015 — Test SLA and verification policy failure case

- **Where:** `PatchIt - Product Spec.md and approved governance register` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Unreviewed fix cannot be counted verified, and risk acceptance never erases finding. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-016 — Inventory Two handoff ownerships inputs

- **Where:** `Suite - Handoff Contracts and Evidence.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `Suite - Handoff Contracts and Evidence.md`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-017 — Freeze Two handoff ownerships interface

- **Where:** `Suite - Handoff Contracts and Evidence.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Consume JudgeIt-owned remediation-tasks.json and produce PatchIt-owned posture-metrics.json over offline one-way files. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-018 — Implement Two handoff ownerships owner

- **Where:** `Suite - Handoff Contracts and Evidence.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `Suite - Handoff Contracts and Evidence.md`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-019 — Test Two handoff ownerships happy case

- **Where:** `Suite - Handoff Contracts and Evidence.md` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Review fixture fields, UUID provenance, window/denominator and importer/exporter owner. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

### JR-020 — Test Two handoff ownerships failure case

- **Where:** `Suite - Handoff Contracts and Evidence.md` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Reject runtime JudgeIt API dependency or unsupported claim of complete GaugeIt data. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never invent asset identity, ticket cardinality or severity rules because a first-pass plan mentions them.

## Phase exit check

Lock boundaries, entity identities, risk acceptance and producer/consumer contracts before migration design. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
