# PatchIt: Product Specification (v1, first pass)

> **2026-11-02 REBASELINE — first-pass spec, no PatchIt application code.** The [suite research](../../Suite%20-%20Research%20Refresh%202026-11-02.md), [handoff contract](../../Suite%20-%20Handoff%20Contracts%20and%20Evidence.md) and [roadmap](../../Suite%20-%20Modernization%20Roadmap.md) are the current planning overlay. No remediation-task JSON schema exists yet; PatchIt's backend/frontend do not exist. Current stack baseline is a candidate, not approved or tested here.

> **Status:** First-pass scoping. Not locked. This document carries the product direction derived from `Suite - Master Spec.md` (sections 8 and 12). It is the starting point for review. Everything in it is open to change until the user signs off, slice by slice, during the build.
> **What this is:** The product spec for PatchIt, the fix layer of the suite. It holds who PatchIt is for, what it does, what it refuses to do, and the high-level feature shape.
> **Last updated:** 2026-07-26.

---

## 1. Product summary

PatchIt is the fix layer of a four-app cybersecurity suite. It sits third in a one-way pipeline:

```
PLogIt (capture)  ->  JudgeIt (judge)  ->  PatchIt (fix)  ->  GaugeIt (understand)
```

The blue team operates on continuous asset ownership, not on time-boxed engagements. Their unit is the production billing server, not the Q3 pentest of a specific client. When the auditor in JudgeIt hands over a report, the blue team needs to track who is patching what, whether the fix worked, and whether the deadline was met.

PatchIt ingests the scored findings from JudgeIt, maps them to specific production assets, runs the remediation workflow, and closes the verification loop. It then exports an aggregated `posture-metrics.json` that GaugeIt, the leadership tool, consumes.

The job of PatchIt is fixing, not scoring and not strategizing. The severity and the SLA came in with the finding from JudgeIt. The leadership view goes out to GaugeIt. PatchIt owns exactly the operational fix.

### Design principles (inherited from the suite)

1. **Fix, do not score.** Severity and SLA came in with the finding. PatchIt runs the remediation workflow against them.
2. **Assets are first-class and continuously owned.** The blue team does not borrow an asset for an engagement. They own it permanently, and the same asset gets re-tested every quarter.
3. **The fix is not done until it is verified.** When an engineer marks a ticket as fixed, the system flags it for a re-test before the ticket formally closes. This is the verification loop.
4. **The handoff out is aggregated, not individual.** PatchIt does not export individual ticket back-and-forth to GaugeIt. It exports the rolled-up picture.

---

## 2. Locked decisions (from the suite master spec)

These come straight from `Suite - Master Spec.md` and are not reopened here.

| # | Decision | Choice |
|---|---|---|
| S1 | Primary entity | The **remediation ticket**, tied to a continuously owned asset. |
| S2 | Primary verb | **Fix.** Map findings to assets, run the remediation workflow, close the verification loop. |
| S3 | Place in the pipeline | Third. Ingests from JudgeIt, produces for GaugeIt. Never speaks to GaugeIt's format, only JudgeIt's. |
| S4 | What it produces | `posture-metrics.json`, an aggregated file of patching data for a cycle. Counts of tickets closed, mean-time-to-remediate, assets still vulnerable. |
| S5 | What it refuses | Scoring severity (JudgeIt's job, the score came in with the finding). Rendering leadership dashboards (GaugeIt's job). Capturing raw pentest activity (PLogIt's job). |
| S6 | Architecture | Shared-nothing. Own database. Connects to JudgeIt and GaugeIt only through the JSON handoff files. |

---

## 3. Tech stack (baseline, not locked)

The baseline is that PatchIt matches PLogIt for consistency across the suite. This makes it easy for one developer to move across the four codebases. Any divergence is a deliberate later decision, recorded in `Suite - To Be Scoped.md` section 6.

| Layer | Choice |
|---|---|
| Backend | Spring Boot 3.5.16, Java 21, Maven |
| Persistence | Spring Data JPA, Hibernate with `ddl-auto: validate`, PostgreSQL 16, Flyway |
| Security | Spring Security, session cookies (httpOnly, Secure, SameSite), CSRF token, BCrypt |
| Frontend | React 18, Vite 6, TypeScript, Tailwind CSS 3.4 |
| CI/CD | GitHub Actions with Semgrep and Trivy, both blocking |
| Deploy | Self-hosted VPS with SSL and a domain (reverse proxy is the deployer's choice) |

**Package root:** `io.muzoo.ssc.patchit`. This keeps the `io.muzoo.ssc` prefix that PLogIt uses.

---

## 4. Core features (high-level, from the master spec)

These are the feature areas the suite master spec section 8 calls out. The detailed behavior of each is part of the scoping work that happens slice by slice.

### 4.1 Asset-centric ticketing

Ingest the `remediation-tasks.json` from JudgeIt and map each finding to the specific production asset that needs patching. Assets are first-class and owned continuously, not borrowed for an engagement. The blue team's worldview is asset-centric, because the same assets keep getting re-tested every quarter.

### 4.2 Remediation Kanban

A workflow board built for patching. The columns are Triage, In Progress, Awaiting Re-test, Resolved, and Risk Accepted. Each ticket carries the SLA clock from JudgeIt. The Kanban transition rules are open and need scoping.

### 4.3 The verification loop

When an engineer marks a ticket as fixed, the system flags it for a re-test by the pentester or auditor to verify the patch before the ticket formally closes. This is the loop that proves the fix actually worked. The re-test request shape and the resolution path are open and need scoping.

### 4.4 SLA tracking

Alerts and countdowns driven by the deadlines JudgeIt set. Breaches surface on the dashboard. The SLA clock starts on ingestion and the breach logic is open and needs scoping.

### 4.5 Risk over time

Open criticals, SLA breaches, recurring findings on the same asset. The blue team's view is historical, because the same assets keep getting re-tested every quarter. The trend model is open and needs scoping.

---

## 5. The handoff contracts

PatchIt owns two handoff contracts. Both are detailed in `Suite - To Be Scoped.md`.

### 5.1 Ingests from JudgeIt: `remediation-tasks.json`

- **Producer:** JudgeIt (not built).
- **Consumer:** PatchIt.
- **Status:** not designed. The field-by-field schema is open. It contains formal findings with severity, CVSS or other scores, CVE references, affected target assets, remediation SLAs, and deadlines. This schema is designed when JudgeIt is scoped, because JudgeIt is the producer.

### 5.2 Produces for GaugeIt: `posture-metrics.json`

- **Producer:** PatchIt.
- **Consumer:** GaugeIt.
- **Status:** not designed. The aggregation shape GaugeIt needs to render heatmaps and trend charts is open. It contains counts of tickets closed, mean-time-to-remediate, assets still vulnerable, SLA breach counts, and severity breakdowns over a period. This schema is designed when PatchIt is scoped, because PatchIt is the producer.

---

## 6. Why PatchIt is a real product, not a reskin

The pentester's job ends when the report ships. The blue team's job starts when the report arrives and never really ends. That continuous, asset-owned, SLA-driven worldview is structurally different from PLogIt's engagement-bounded capture and from JudgeIt's finding-bounded judgment.

The primary entity changes from the finding (curated, scored, judgment-shaped) to the remediation ticket (operational, asset-bound, lifecycle-shaped). The user changes from the auditor (judging from above) to the engineer (fixing in the trenches). The output changes from a list of remediation tasks (curated and scored) to aggregated posture metrics (rolled up and trended).

That is why PatchIt is a separate app and not a feature inside JudgeIt. If PatchIt's operational fix lived inside JudgeIt, the clean judge-do-not-fix principle would collapse.

---

## 7. What PatchIt deliberately does not do

- **It does not score severity.** That was JudgeIt's job, and the score came in with the finding.
- **It does not render leadership dashboards.** That is GaugeIt's job.
- **It does not capture raw pentest activity.** That is PLogIt's job.

These boundaries are the product. If PatchIt started doing GaugeIt's job or PLogIt's job, the clean separation would collapse and the suite would turn back into a monolith.

---

## 8. Open scoping items

Everything that is not yet decided lives in `Suite - To Be Scoped.md`. For PatchIt specifically, the open items are:

- The asset data model (fields, the continuous ownership model, how an asset maps to multiple findings over time).
- The remediation ticket data model (lifecycle, the SLA clock, the re-test and verification loop).
- The Kanban transition rules (the legal moves between Triage, In Progress, Awaiting Re-test, Resolved, and Risk Accepted).
- The API contract (ingestion endpoint, ticket CRUD, the Kanban transition endpoint, the verification loop endpoints, the cycle export endpoint).
- The `posture-metrics.json` export schema (the contract PatchIt owns and GaugeIt consumes).
- The cycle aggregation model (how individual tickets roll up into a monthly posture snapshot).
- The UUID golden thread convention (how the finding ID and the source PLogIt log UUID are carried on each ticket).

Each of these is scoped and signed off during the build, slice by slice, and the decision moves into this spec as a locked item.

---

## 9. Deferred or out of scope (v1)

- Automated ingestion scheduling. Ingestion is a manual file import for v1.
- Live network sync with JudgeIt or GaugeIt. The file handoff is the baseline.
- Backward status updates to JudgeIt. The flow is strictly one-way.
- Real-time collaboration on the same ticket by multiple engineers.

---

*End of first-pass Product Spec. This is the starting point for review, not a locked document. Each section is refined and locked during the build.*


## 2026-11-02 research-derived requirements (proposed; not locked)
- Treat remediation as an asset-by-finding workflow with explicit stable asset IDs, inherited source finding/log IDs, tenant boundaries, repeated-import idempotency and conflict/reopen rules.
- Define exact legal ticket transitions, timezones, SLA pause/override, assignee authority, risk acceptance reason/expiry and re-test evidence. “Engineer says fixed” must not imply independently verified resolution.
- Distinguish CVSS severity from exploit likelihood and impact; optional FIRST EPSS and CISA KEV (where valid CVEs exist) are *prioritization signals*, never automatic certification or full risk scoring. https://www.first.org/epss/ .
- Version the remediation-tasks import and posture-metrics export with fixtures, hash/provenance, count/period denominators and repeated export semantics before implementation.
- Test permissions, cross-tenant object isolation, business workflow abuse, notifications and audit history; actual backend/frontend still pending.
