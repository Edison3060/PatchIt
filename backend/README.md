# PatchIt Session 01 domain core (Java 21, provisional)

The standalone JDK21 package `io.muzoo.ssc.patchit.domain` defines the *local domain boundary only* for owner-authorized, assumed JudgeIt offline file input. It deliberately does not introduce a second production backend, Spring application, a database migration, a network dependency, or JudgeIt-owned source code. Foundation/DB/Auth and HTTP are later roadmap phases.

## Implemented

- `RemediationCore` holds tenant-scoped assets with generated UUID identities, immutable imported finding identities/scores/provenance, ticket IDs separate from source IDs, a ticket per approved source finding × asset, a small in-memory audit history and preflight-then-commit import logic.
- A trusted `Actor` with explicit scoped permissions is required for creating an asset, importing and reading. Uploaded JSON never establishes permissions; future server auth will build Actor from a validated session.
- Unknown/cross-tenant assets, conflicting findings, unauthorized imports and duplicate ticket mappings fail before mutation. Identical repeats preserve ticket IDs and avoid duplicate ticket-create audit entries.
- `ProvisionalJudgeItAdapter` parses strictly bounded offline JSON `patchit-provisional/0`, denies direct PLogIt claims and requires a trusted configured producer namespace. It is not a substitute for real producer signing/authentication.

## Run checks

With JDK 21 and Python `jsonschema` installed:

```sh
sh scripts/test_domain.sh
```

This runs `javac --release 21`, Java assertions and JSON Schema fixture validation. On the 2026-11-06 local test mirror, 1,045 assertions passed, with 40 concurrent imports **within one JVM instance** and 1,000 malformed-JSON cases. The source is SHA-verified against GitHub Git blob IDs in the session log.

## Not implemented

No Spring Boot POM, PostgreSQL, Flyway schema, independent process persistence, HTTP endpoint, authenticated session, CSRF protection, actual producer export verification, consumer export, workflow retest, risk acceptance or production path exists. JDK synchronized locks are **not** a database uniqueness guarantee across workers. In-memory audit records disappear on process restart. These are explicit later integration and acceptance gates, not hidden successes.

When the Spring Boot server arrives, adapt the DTOs into authenticated controller/service/repository flows with tenant-scoped SQL constraints, transactions and persisted audit and retest evidence. Replace the provisional parser with a supported JSON library and a producer-reviewed adapter without modifying JudgeIt's own fields or accidentally conflating a claimed fix with verified resolution.
