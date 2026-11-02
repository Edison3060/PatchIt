# PatchIt

**Status (2026-11-02): planning and infrastructure scaffolding only.** No Java backend, React frontend, tests, CI workflow or deployed application has been verified in this repository.

This repository is the independent **PatchIt application** in the RES suite. It is intentionally separate from the master planning repository and the other application codebases. Each app owns its own database, and the approved baseline exchanges JSON **offline and one-way**.

## Start here

1. Read [local planning guide](planning/README.md) and the [full 240-task Junior roadmap](planning/RES-application-plan/PatchIt%20Workspace/Project%20Info/08-junior-execution-roadmap/README.md).
2. Review the [current suite research](planning/RES-application-plan/Suite%20-%20Research%20Refresh%202026-11-02.md), the [master specification](planning/RES-application-plan/Suite%20-%20Master%20Spec.md), and [unresolved scoping choices](planning/RES-application-plan/Suite%20-%20To%20Be%20Scoped.md).
3. Read the application's Product Spec, Build Plan, HANDOFF, rules and complete Junior roadmap before writing code.
4. Develop locally on a Git branch and record evidence for JR-001–JR-240. **Do not push or deploy unless the owner explicitly authorizes it.**

The root `Caddyfile` and `docker-compose*.yml` are **unverified scaffolding**, not a functioning application. The archived July-era README remains available under `planning/RES-application-plan/PatchIt Workspace/PatchIt/README.md`; its references to existing CI and environment templates are historical and should not be treated as files proven to exist here.
