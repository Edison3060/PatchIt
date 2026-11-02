# PatchIt — Offline Builder Lead reading guide

This local repository's root **is** the application implementation folder. The source RES blueprint was under `PatchIt Workspace/PatchIt/`; translate those implementation path prefixes to this repository root. Never create a nested second app source tree under `planning/`.

**Plan source:** `Edison3060/RES-application-plan` at `596f8a1ad0997f2cdacfcc859107f3b642e2e545`, mirrored into `planning/RES-application-plan/`. The plan and JR-001–JR-240 are preserved verbatim. The archived `PatchIt Workspace/PatchIt/README.md` inside planning was based on July scaffold assumptions; rely on verified root files and 2026 research.

**Read order:** shared 2026 research, master spec, handoff contracts, open decisions, `PatchIt Workspace/Rules to Follow/`, application Product Spec / Build Plan / HANDOFF, then **all** `PatchIt Workspace/Project Info/08-junior-execution-roadmap/` files. Some docs suggest files that are **not** in the current scaffold: check before relying on them.

**Process:** GLM 5.3 is the fixed Builder Lead; DeepSeek V4.1 1017 is fixed for all coding subagents. Lead may inspect, coordinate, review, run tests, track and commit; only subagents write implementation code and tests. Each JR checkpoint uses local Git and actual test/evidence records. Unresolved schema, tenant, identity and privacy policies remain BLOCKED until owner signoff. Never push/fetch/pull Git, deploy, access production or run network operations in offline sessions.

**Scope caveat:** Shared suite README includes links to other app workspaces; they are intentionally not mirrored here. Use canonical RES planning repo for other apps. The target application's roadmap and relative suite documents are mirrored at original paths.
