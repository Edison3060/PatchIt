# PatchIt

**Status (2026-11-06): provisional Java 21 domain module on the Phase 01 development branch, not a running application.** The branch has an in-memory domain core, local JudgeIt compatibility-draft JSON adapter, fixtures and standalone Java tests. There is still no Spring Boot server, database migration, React frontend, HTTP API, verified producer interoperability, CI workflow or production deployment.

This repository is the independent **PatchIt application** in the RES suite. It is intentionally separate from the master planning repository and the other application codebases. Each app owns its own database, and the approved baseline exchanges JSON **offline and one-way**.

## Start here

1. Read [local planning guide](planning/README.md) and the [full 240-task Junior roadmap](planning/RES-application-plan/PatchIt%20Workspace/Project%20Info/08-junior-execution-roadmap/README.md).
2. Review the [current suite research](planning/RES-application-plan/Suite%20-%20Research%20Refresh%202026-11-02.md), the [master specification](planning/RES-application-plan/Suite%20-%20Master%20Spec.md), and [unresolved scoping choices](planning/RES-application-plan/Suite%20-%20To%20Be%20Scoped.md).
3. Read the application's Product Spec, Build Plan, HANDOFF, rules and complete Junior roadmap before writing code.
4. Develop on the approved phase branch, record actual JR evidence and commit/push checkpoints. Owner has approved Session 01 GitHub work; **production deployment still requires separate explicit approval.**

The root `Caddyfile` and `docker-compose*.yml` are **unverified scaffolding**, not a functioning application. The archived July-era README remains available under `planning/RES-application-plan/PatchIt Workspace/PatchIt/README.md`; its references to existing CI and environment templates are historical and should not be treated as files proven to exist here.

## Current Phase 01 provisional domain test

The standalone, JDK-only domain code is under `backend/src/main/java/io/muzoo/ssc/patchit/domain`. It is **not** the planned Spring Boot application. `contracts/patchit-provisional-judgeit-v0.schema.json` is PatchIt's local assumed offline JSON consumer adapter, not a producer-approved JudgeIt schema. Keep the one-way JSON boundary and preserve source IDs and scores.

With Java 21, Python 3 and Python `jsonschema` installed, run `sh scripts/test_domain.sh`. The last local run passed 1,047 Java assertions (including 40 concurrent imports within one instance) and validated one positive plus three negative schema fixtures. These checks do not establish HTTP auth, PostgreSQL persistence, multi-instance concurrency or actual JudgeIt compatibility. See [Phase 01 local test evidence](docs/phase-01/TEST-EVIDENCE-V0.md) and [session handoff](docs/junior-execution/SESSION-HANDOFF.md).
