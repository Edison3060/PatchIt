# Phase 08 — Retest, resolution and risk acceptance

**Prerequisites:** Phase 07 accepted. **Exit gate:** Separate an engineer's claim of a fix from independent verification and time-bound risk exception.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-141 — Inventory Fix submission and retest request inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-142 — Freeze Fix submission and retest request interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Assignee submits fix evidence, version and request for independent verifier review. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-143 — Implement Fix submission and retest request owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-144 — Test Fix submission and retest request happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Ticket moves to Awaiting Retest with submitted evidence and selected verifier. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-145 — Test Fix submission and retest request failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/RetestService.java and web/VerificationController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Self-verified fix and missing evidence cannot claim RESOLVED. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-146 — Inventory Independent validation record inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-147 — Freeze Independent validation record interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Verification stores actor, method, observedAt, passed/failed, evidence reference and reviewed policy. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-148 — Implement Independent validation record owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-149 — Test Independent validation record happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Authorized verifier marks passed with traceable evidence and ticket resolves once. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-150 — Test Independent validation record failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/Verification.java and repository` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Failed retest or conflicting verification leaves open/reopened state. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-151 — Inventory Reopen and recurrence inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-152 — Freeze Reopen and recurrence interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Failed retest or recurring evidence reopens ticket preserving prior fix, SLA and source history. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-153 — Implement Reopen and recurrence owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-154 — Test Reopen and recurrence happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Reopen verified ticket and observe new transition with original UUID and audit. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-155 — Test Reopen and recurrence failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/service/TicketWorkflowService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Repeated reopen event or stale source import cannot duplicate ticket. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-156 — Inventory Risk exception with expiry inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-157 — Freeze Risk exception with expiry interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Only designated approver can accept risk with reason, scope, owner, expiry and recertification. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-158 — Implement Risk exception with expiry owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-159 — Test Risk exception with expiry happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Accepted exception appears separately from fixed count and expires under fake clock. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

### JR-160 — Test Risk exception with expiry failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/domain/RiskAcceptance.java and service/RiskAcceptanceService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing approver, expired acceptance or empty rationale cannot suppress risk. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Do not close unresolved tickets or erase vulnerabilities after an unchecked engineer action.

## Phase exit check

Separate an engineer's claim of a fix from independent verification and time-bound risk exception. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
