# PatchIt - Planning Questions

> **2026-11-02 REBASELINE:** PatchIt is scaffolding only; **no implemented backend, frontend or tested app features**. Slice 0 only. Remediation-task JSON, asset identity, risk acceptance and verified retest require design approval. Read [2026 suite research](../../Suite%20-%20Research%20Refresh%202026-11-02.md) and [modernization roadmap](../../Suite%20-%20Modernization%20Roadmap.md). Old details below are historical, not current version/status claims.

> **What this is:** Decision provenance. Each round of questions and answers that shapes PatchIt is recorded here, so the reasoning behind a decision is never lost. Mirrors the role of `PLogIt - Planning Questions.md` in the PlogIt workspace.
> **Related artifacts:** [`PatchIt - Product Spec.md`](./PatchIt%20-%20Product%20Spec.md) (the bible), [`PatchIt - Process Log.md`](./PatchIt%20-%20Process%20Log.md) (decisions log).

---

## How this file is used

This file is empty on purpose. It fills when there are questions that need the user's input before a slice can be scoped. Questions are batched in one round, never dripped one at a time, per Master Prompt Section 1.

Each round records:

- The context that prompted the questions.
- The questions, batched.
- The answers, once the user replies.
- A note on how each answer changes the plan.

The first round happens when the open items in `Suite - To Be Scoped.md` start to be scoped. The most likely first round covers the asset data model, the ticket lifecycle, the Kanban transition rules, and the `posture-metrics.json` schema.

---

## Rounds

_No rounds yet. The first round is appended here when scoping begins._

<!-- Append new rounds below this line. -->


## 2026-11-02 research questions (unanswered)
- Which roles, tenants, import/export permissions, evidence classifications and retention are required?
- What versioned schema, IDs, manifests, hash validation and repeat-import policy will connect the apps?
- Which supported Java/Node/Spring/React/PostgreSQL versions actually build and pass security tests?
- What approval, verification and deployment gates replace assumptions in the July plan?
