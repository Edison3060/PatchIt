# JR-051: CSRF, API limits and audit inventory (2026-11-11 UTC)

Scope: Session06 Phase03, GitHub branch `work/patchit-phase-03` at baseline `6135f641838d1637a6652a3e7affb746deeb4a7d`. Original JR-051 is an inventory only; no independent approval is inferred.

## Verified present
- `FoundationSecurity.java` enables Spring Security default CSRF and exposes unauthenticated GET `/api/auth/csrf`, form POST login, protected GET reads and authenticated logout.
- `AuthController.csrf` returns a header name and synchronizer token; `application.yaml` marks session cookie HttpOnly/Secure/SameSite Strict with twenty-minute timeout.
- `ActiveMembership` checks live scoped role/active status; `TenantScopedRepository` has internal SQL writes but none are HTTP-mapped.

## Verified absent and defects
- GitHub recursive tree (233 entries) has no `AuditService`, audit migration/table, API payload budget, rate/flood filter, audit HTTP tests or runnable CI security workflow on the phase branch.
- **Critical prerequisite:** The exact fetched V2 migration blob `978fdd431c30e5b2ca4ef9f38d0df9aac4393e64` contains repeated CREATE TABLE text inserted within its BCrypt CHECK. It is invalid SQL. Earlier Session05 assertions of corrected V2 do not reflect this GitHub blob. Do not run migration as is, and never rewrite a migration already applied. No evidence V2 has been applied anywhere; repair is permitted on this unmerged development branch for clean disposable databases only, after explicitly checking migration history in any existing database.
- Tenant-scoped role grants and independent reviewer for DEC-03 remain unsigned, so do not expose ticket or role-changing HTTP routes.

## Recommended safe scope and test constraints
Keep Spring session synchronizer CSRF enabled. Use fail-closed bounded input/rate policy and a separately auditable, transactional server-side record, but do not expose unapproved high-impact mutations. Add isolated synthetic positive/negative cases, curl scripts for loopback disposable HTTPS, static source/SQL checks; require real Maven/PostgreSQL/Flyway/browser/HTTP/CI and review before DONE for implementation or acceptance JRs. Use no sensitive request data in logs or source. Revert unmerged commits if rejected. No production deployment or shared databases.
