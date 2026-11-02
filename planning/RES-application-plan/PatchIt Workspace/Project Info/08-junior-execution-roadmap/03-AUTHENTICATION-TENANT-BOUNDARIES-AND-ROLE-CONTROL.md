# Phase 03 — Authentication, tenant boundaries and role control

**Prerequisites:** Phase 02 accepted. **Exit gate:** No user can change another tenant's assets, tickets, SLAs or risk decisions.

**Status:** PatchIt is not implemented; only basic infrastructure scaffolding exists. Every JR starts NOT STARTED. Proposed Java/React paths must be created and verified, not assumed present. User decisions on schema, asset policy, auth and SLA must be approved at their designated gates.

### JR-041 — Inventory User session and membership inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-042 — Freeze User session and membership interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Agree role matrix for team member, asset owner, verifier, risk approver and administrator. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-043 — Implement User session and membership owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-044 — Test User session and membership happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Login, logout, session expiry and valid role check pass with synthetic accounts. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-045 — Test User session and membership failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and web/AuthController.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Stolen cookie, invalid password or anonymous ticket edit rejected. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-046 — Inventory Tenant-safe repository queries inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-047 — Freeze Tenant-safe repository queries interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Every API operation constrains tenant and owner/assignment where applicable. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-048 — Implement Tenant-safe repository queries owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-049 — Test Tenant-safe repository queries happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Tenant A views/updates authorized asset and ticket while tenant B remains invisible. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-050 — Test Tenant-safe repository queries failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security/TenantGuard.java and repositories` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: IDOR and cross-tenant UUID spoof are denied without disclosure. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-051 — Inventory CSRF, API limits and audit inputs

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-052 — Freeze CSRF, API limits and audit interface

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Mutations require CSRF; bounded imports/notes; privilege changes and ticket state audited. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-053 — Implement CSRF, API limits and audit owner

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-054 — Test CSRF, API limits and audit happy case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Authorized write persists exactly once with actor and bounded audit metadata. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-055 — Test CSRF, API limits and audit failure case

- **Where:** `proposed backend/src/main/java/io/muzoo/ssc/patchit/security and service/AuditService.java` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Missing CSRF, oversized notes and request flood fail with no mutation. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-056 — Inventory Protected React navigation inputs

- **Where:** `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Read `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts`, existing product docs, the direct upstream producer's approved schema and relevant owner decisions. Identify exact missing source and prerequisite files.
- **Pass / evidence:** Record evidence of what actually exists, approved dependencies, owners and any BLOCKED decisions. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-057 — Freeze Protected React navigation interface

- **Where:** `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Define the smallest domain model, API/JSON field contract and validation fixtures for this behavior: Routes and error pages reflect real authenticated session, not guessed user/tenant. Resolve naming, nullability and tenant security before code.
- **Pass / evidence:** Reviewer approves typed/schema contract and at least one valid and one invalid fixture. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-058 — Implement Protected React navigation owner

- **Where:** `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Create only the owning backend service, migration, HTTP endpoint or React UI indicated by `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts`, using approved interfaces. Keep imported IDs immutable and transactions server-owned.
- **Pass / evidence:** Code compiles and relevant unit/integration tests build; source paths and migration version recorded. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-059 — Test Protected React navigation happy case

- **Where:** `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** On isolated synthetic tenant data, execute: Signed-in blue team member reaches own board on keyboard and phone. Validate returned API fields, database state, audit and browser output if relevant.
- **Pass / evidence:** Observed results match each expected value with repeatable command, input fixture and Git SHA. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

### JR-060 — Test Protected React navigation failure case

- **Where:** `proposed frontend/src/App.tsx, pages/Login.tsx and lib/api.ts` (future file/contract unless already in the scaffold).
- **Do exactly:** Attempt: Session expiration and protected deep link show safe sign-in flow. Require an explicit safe response, no unauthorized state mutation and an actionable debug record. Re-run after changes.
- **Pass / evidence:** Negative/race result is reproducible; no data leaks, duplicate side effects or hidden client-only enforcement. Attach exact command/HTTP result, expected versus actual, test revision, owner and rollback in tracker.
- **Mistake to avoid:** Client role flags and hidden buttons are not server-side authorization.

## Phase exit check

No user can change another tenant's assets, tickets, SLAs or risk decisions. Audit blockers, rerun prior smoke/negative tests, and log the next exact JR. A source file does not count as a running system.
