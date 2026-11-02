# Phase 06 — Remediation ticket workflow

**Prerequisites:** Phase 05 accepted. **Exit gate:** Implement atomic, audited per-asset remediation with explicit legal state transitions.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-101 — Inventory Ticket identity and uniqueness inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-102 — Freeze Ticket identity and uniqueness interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Ticket uses local UUID and stable tenant+sourceFinding+asset idempotency key. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-103 — Implement Ticket identity and uniqueness owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-104 — Test Ticket identity and uniqueness happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Single accepted source pair creates one ticket with immutable reference fields. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-105 — Test Ticket identity and uniqueness failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Ticket.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate import/creation race yields one ticket without overwritten owner. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-106 — Inventory State machine and assignments inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-107 — Freeze State machine and assignments interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Define TRIAGE, IN_PROGRESS, AWAITING_RETEST, RESOLVED, RISK_ACCEPTED and legal transitions. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-108 — Implement State machine and assignments owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-109 — Test State machine and assignments happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Authorized assignee transitions Triage→In Progress→Awaiting Retest and records event. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-110 — Test State machine and assignments failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Invalid Resolved-from-Triage or forged state transition denied. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-111 — Inventory Notes, artifacts and work log inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-112 — Freeze Notes, artifacts and work log interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Work notes, proposed fix and attachment metadata are tenant-scoped, timestamped and append-audited. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-113 — Implement Notes, artifacts and work log owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-114 — Test Notes, artifacts and work log happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Member adds safe note/evidence and activity feed preserves order and actor. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-115 — Test Notes, artifacts and work log failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/TicketActivity.java and web/TicketController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: HTML injection, foreign attachment and unapproved deletion rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-116 — Inventory Concurrent edits and audit inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-117 — Freeze Concurrent edits and audit interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Optimistic revisions, request IDs and transaction boundaries protect status, owner and SLA mutations. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-118 — Implement Concurrent edits and audit owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-119 — Test Concurrent edits and audit happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Two actors update ticket; one succeeds and other receives explicit 409. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

### JR-120 — Test Concurrent edits and audit failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java and event journal` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Duplicate click, stale version and server fault cannot double transition. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not count kanban drag-drop as persisted success without server validation.

## Phase exit check

Implement atomic, audited per-asset remediation with explicit legal state transitions. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
