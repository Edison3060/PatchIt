# PatchIt - Process Log

> **2026-11-02 REBASELINE:** This document preserves July context. Only scaffolding / Slice 0 exists. Do not interpret the planned backend, frontend, auth, dashboards or imports as working features. Choose supported dependency versions when implementation starts, not from this archived July README. See [suite research](../../Suite%20-%20Research%20Refresh%202026-11-02.md), [implementation roadmap](../../Suite%20-%20Modernization%20Roadmap.md).

> **What this is:** Structured process record for building PatchIt. One entry per build increment, plus entries for decisions and milestones worth remembering. Per Master Prompt Section 5.
> **Convention:** Chronological, oldest first. New entries append at the bottom.
> **Related artifacts:** [`PatchIt - Product Spec.md`](./PatchIt%20-%20Product%20Spec.md) (the bible), [`PatchIt - Build Plan.md`](./PatchIt%20-%20Build%20Plan.md) (the slice roadmap), `../../Rules to Follow/Master Prompt.md` (constitution).

---

## How this log is kept

This log is empty on purpose. It fills as PatchIt is built. One entry per build increment (each reviewed slice), plus entries for decisions and milestones worth remembering.

- The first entry is written when Slice 1 (the Spring Boot skeleton) is signed off.
- Decision entries are written whenever a product or technical decision is made, with the context, the decision, the alternatives weighed, and the reasoning.
- Milestone entries are written for non-code events (deploys, scope changes, scan-fixing episodes) that the user will want to remember.
- Each entry is drafted when the increment is presented and written on approval, so it is reviewed while it is fresh.

---

## Entry templates

**Chunk (per sign-off):**
```
### [YYYY-MM-DD] · Slice N - <title>
- What: <plain-language summary of what this slice does>
- Why / approach: <method or reasoning, and why this over alternatives>
- Decision: Approved first pass  -OR-  Revised: <what changed> -> Approved
- Roadblock -> resolution: <what was unclear or blocked, and how it got past, or "none">
- Learning / note: <anything worth keeping for later>
- Reference: <commit hash, link, file, or location>
```

**Milestone / decision (non-code):**
```
### [YYYY-MM-DD] · Decision - <title>        (or: Milestone - <title>)
- Context: <what prompted it>
- Decided: <the outcome>
- Alternatives weighed: <reasoning>
- Note: <optional>
```

---

## Log

_The first entry is appended here when Slice 1 is signed off._

<!-- Append new entries below this line. -->

### 2026-07-26 · Milestone - Scaffolding in place, plan locked
- Context: PatchIt is the recommended third build in the suite. The workspace and the repo scaffolding needed to be in place before any application code is written, and the open design work needed a single home so it is not lost.
- What happened / decided: Created the PatchIt Workspace with the PlogIt-style layout (the `PatchIt/` repo, plus `Project Info/`, `Rules to Follow/`). The repo holds the config layer only: docker-compose dev and prod, CI with SHA-pinned actions and Trivy as a CLI binary and Semgrep excluding `.env.example`, environment template, Caddyfile, README, and empty `backend/` and `frontend/` dirs. No application code. The Project Info holds a first-pass Product Spec (the bible, derived from `Suite - Master Spec.md` section 8), a first-pass Build Plan (slice roadmap, all pending), and empty templates for this Process Log, the Knowledge Base, the Planning Questions, and the HANDOFF. Also created `Suite - To Be Scoped.md` at the suite root as the single home for the open cross-app design work (the three JSON handoff schemas, the per-app data models and API contracts, the UUID golden thread convention).
- Why / alternatives weighed: The repo scaffolding mirrors the shape of `example_scaffolding/` (config layer plus empty dirs, no application code), but the content follows PlogIt's conventions, not the example's. The example is someone else's GRC project, so its content was not copied. The deploy job was deliberately left out of CI, because the deploy is environment-specific (domain, Certbot, VM, VPS), and a person downloading the project does the deploy themselves. The pipeline and deploy tooling itself (CI, prod compose, Caddy template) stays in the repo, because a deployer expects those to already be there. The open design work lives in one top-level file rather than scattered across the Product Specs, so it is easier to track.
- Learning / talk note: PatchIt is the app where the worldview shifts from engagement-bound (PLogIt) and finding-bound (JudgeIt) to asset-bound and continuous. The scaffolding is identical in shape to the other two apps, but the Product Spec and Build Plan reflect that the primary entity is the remediation ticket tied to a continuously owned asset. The scaffolding is a thin layer by design, and the real work starts at Slice 1.


## 2026-11-02 — documentation-only research rebaseline
- Inspected the actual PLogIt source at 28aa156 and current suite plans; verified no PatchIt application code exists.
- Updated planning and handoff references, identified schema gaps and left features pending. No backend/frontend implementation or test sign-off claimed.
- Refer to the suite research, evidence contract and roadmap for proposed next steps. This entry records research, not development progress.
