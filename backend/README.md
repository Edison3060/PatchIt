# Resolve Session 01 domain core (Java 21, provisional)

The standalone JDK21 package `io.muzoo.ssc.resolve.domain` defines the *local domain boundary only* for owner-authorized, assumed Rescore offline file input. It deliberately does not introduce a second production backend, Spring application, a database migration, a network dependency, or Rescore-owned source code. Foundation/DB/Auth and HTTP are later roadmap phases.

## Implemented

- `RemediationCore` holds tenant-scoped assets with generated UUID identities, immutable imported finding identities/scores/provenance, ticket IDs separate from source IDs, a ticket per approved source finding × asset, a small in-memory audit history and preflight-then-commit import logic.
- A trusted `Actor` with explicit scoped permissions is required for creating an asset, importing and reading. Uploaded JSON never establishes permissions; future server auth will build Actor from a validated session.
- Unknown/cross-tenant assets, conflicting findings, unauthorized imports and duplicate ticket mappings fail before mutation. Identical repeats preserve ticket IDs and avoid duplicate ticket-create audit entries.
- `ProvisionalRescoreAdapter` parses strictly bounded offline JSON `resolve-provisional/0`, denies direct Research claims and requires a trusted configured producer namespace. It is not a substitute for real producer signing/authentication.

## Run checks

With JDK 21 and Python `jsonschema` installed:

```sh
sh scripts/test_domain.sh
```

This runs `javac --release 21`, Java assertions and JSON Schema fixture validation. On the 2026-11-06 local test mirror, 1,045 assertions passed, with 40 concurrent imports **within one JVM instance** and 1,000 malformed-JSON cases. The source is SHA-verified against GitHub Git blob IDs in the session log.

## Not implemented

No Spring Boot POM, PostgreSQL, Flyway schema, independent process persistence, HTTP endpoint, authenticated session, CSRF protection, actual producer export verification, consumer export, workflow retest, risk acceptance or production path exists. JDK synchronized locks are **not** a database uniqueness guarantee across workers. In-memory audit records disappear on process restart. These are explicit later integration and acceptance gates, not hidden successes.

When the Spring Boot server arrives, adapt the DTOs into authenticated controller/service/repository flows with tenant-scoped SQL constraints, transactions and persisted audit and retest evidence. Replace the provisional parser with a supported JSON library and a producer-reviewed adapter without modifying Rescore's own fields or accidentally conflating a claimed fix with verified resolution.

## Session 03 Phase 02 source foundation (2026-11-07)
The `work/resolve-phase-02` branch has an **unverified Spring Boot4.1.2/Java21 source scaffold** and Resolve-only PostgreSQL16/Flyway V1, not a proven running server. It includes fail-closed required configuration, health-only public route, deny-by-default other routes, tenant+issuer scoped asset/ticket/import batch DB constraints, and synthetic contracts/tests. `sh scripts/test_phase02_offline.sh` passes locally (exit0): 9 Java checks, four JSON outcomes, 12 static DDL markers, five Flyway flags, three guarded SQL fixtures with seven intended negative SQL cases. Maven/PostgreSQL/Docker not present; no HTTP/real SQL/CI/producer compatibility claim. Phase02 draft [PR #2](https://github.com/Edison3060/RES-Resolve/pull/2) stacked on unmerged Phase01 PR #1; no deployment. Read `docs/junior-execution/SESSION-HANDOFF.md` and `docs/phase-02/DB-TEST-EVIDENCE.md` for exact limitations.
