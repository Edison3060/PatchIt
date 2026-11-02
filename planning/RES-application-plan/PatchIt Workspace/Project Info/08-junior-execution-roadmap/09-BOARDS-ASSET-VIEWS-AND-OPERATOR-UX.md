# Phase 09 — Boards, asset views and operator UX

**Prerequisites:** Phase 08 accepted. **Exit gate:** Let blue teams manage actual tickets with server-consistent filtering and accessible controls.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-161 — Inventory Ticket Kanban board inputs

- **Where:** `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-162 — Freeze Ticket Kanban board interface

- **Where:** `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Columns reflect server state and legal transitions, optimistic UX reconciles to backend. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-163 — Implement Ticket Kanban board owner

- **Where:** `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-164 — Test Ticket Kanban board happy case

- **Where:** `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Keyboard user moves permitted ticket and sees persisted state after refresh. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-165 — Test Ticket Kanban board failure case

- **Where:** `proposed frontend/src/pages/TicketBoard.tsx and lib/tickets.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Unauthorized drag, stale version and network failure restore correct column. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-166 — Inventory Ticket detail and audit inputs

- **Where:** `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-167 — Freeze Ticket detail and audit interface

- **Where:** `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Show source finding, asset, severity, SLA clock, remediation and independent retest trail. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-168 — Implement Ticket detail and audit owner

- **Where:** `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-169 — Test Ticket detail and audit happy case

- **Where:** `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Authorized viewer follows source provenance and full timeline without mutating evidence. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-170 — Test Ticket detail and audit failure case

- **Where:** `proposed frontend/src/pages/TicketDetail.tsx and components/TicketTimeline.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Expired role, missing attachment and malformed Markdown handled safely. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-171 — Inventory Asset inventory and ownership view inputs

- **Where:** `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-172 — Freeze Asset inventory and ownership view interface

- **Where:** `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Display stable asset identity, aliases, owner, active/reopened findings and history. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-173 — Implement Asset inventory and ownership view owner

- **Where:** `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-174 — Test Asset inventory and ownership view happy case

- **Where:** `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Search and filter by asset, team and state with correct tenant boundary. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-175 — Test Asset inventory and ownership view failure case

- **Where:** `proposed frontend/src/pages/Assets.tsx and pages/AssetDetail.tsx` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Ambiguous alias and no results never cross-link another tenant. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-176 — Inventory Search, filters and accessibility inputs

- **Where:** `proposed frontend/src/components/Filters.tsx and UI accessibility tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/components/Filters.tsx and UI accessibility tests`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-177 — Freeze Search, filters and accessibility interface

- **Where:** `proposed frontend/src/components/Filters.tsx and UI accessibility tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Backend pagination/filter/sort stable under large ticket set; keyboard, mobile and contrast supported. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-178 — Implement Search, filters and accessibility owner

- **Where:** `proposed frontend/src/components/Filters.tsx and UI accessibility tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/components/Filters.tsx and UI accessibility tests`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-179 — Test Search, filters and accessibility happy case

- **Where:** `proposed frontend/src/components/Filters.tsx and UI accessibility tests` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Run device/browser filter/sort with accurate counts and announced errors. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

### JR-180 — Test Search, filters and accessibility failure case

- **Where:** `proposed frontend/src/components/Filters.tsx and UI accessibility tests` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Stale page cursor, keyboard trap and unsupported screen size block UI gate. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Never make UI-only state or filters authoritative for SLA/verification.

## Phase exit check

Let blue teams manage actual tickets with server-consistent filtering and accessible controls. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
