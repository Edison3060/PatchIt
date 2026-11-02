# Phase 07 — SLA clocks and escalation engine

**Prerequisites:** Phase 06 accepted. **Exit gate:** Use authoritative time, explicit calendars and immutable breach history.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-121 — Inventory Imported SLA provenance inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-122 — Freeze Imported SLA provenance interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Preserve JudgeIt dueAt, policyVersion, source event time and reviewable import timestamp. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-123 — Implement Imported SLA provenance owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-124 — Test Imported SLA provenance happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Ticket dueAt equals source JSON instant and displays UTC plus user locale. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-125 — Test Imported SLA provenance failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaRecord.java and migration` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing timezone or user-modified dueAt without privileged override refused. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-126 — Inventory Server clock and pause semantics inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-127 — Freeze Server clock and pause semantics interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Approved elapsed/business time, pauses, reopen and resumption use server time and versioned rules. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-128 — Implement Server clock and pause semantics owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-129 — Test Server clock and pause semantics happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Advance fake clock across weekend/holiday and verify state matches approved policy. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-130 — Test Server clock and pause semantics failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaClockService.java and FakeClock tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Double-pause, negative duration and expired override cannot erase accrued time. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-131 — Inventory Escalation and notifications inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-132 — Freeze Escalation and notifications interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Thresholds and recipient routing require approved policy; delivery retry is idempotent. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-133 — Implement Escalation and notifications owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-134 — Test Escalation and notifications happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Cross due threshold, create one escalation event and observe resend policy. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-135 — Test Escalation and notifications failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/SlaEscalationService.java and notification/outbox` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Repeated background tick and transient delivery failure cannot produce infinite alerts. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-136 — Inventory Breach history and reporting inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-137 — Freeze Breach history and reporting interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Store dueAt, breachAt, active/pause intervals and remedial outcome append-only for metrics. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-138 — Implement Breach history and reporting owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-139 — Test Breach history and reporting happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Ticket timeline and breach count reconcile at as-of timestamp. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

### JR-140 — Test Breach history and reporting failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/SlaEvent.java and web/SlaController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Backdated edit and unauthorized exception cannot rewrite past breaches. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never infer deadline or pause rules from client-local clock or badge color.

## Phase exit check

Use authoritative time, explicit calendars and immutable breach history. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
