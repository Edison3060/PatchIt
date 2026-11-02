# PatchIt - Build Plan (Slice Roadmap, first pass)

> **2026-11-02 STATUS:** Slice 0 scaffolding only; Slices 1–11 pending. Before import work, approve JudgeIt's producer-owned remediation-task schema, continuous asset identity, risk-acceptance authority, retest proof and SLA clock rules. Read [roadmap](../../Suite%20-%20Modernization%20Roadmap.md).

> **Purpose:** The slice-by-slice roadmap for building PatchIt. The slices are first-pass and are refined as the open items in `Suite - To Be Scoped.md` are scoped and signed off.
> **Status legend:** done / in progress / pending / deferred. All slices are pending, because no application code exists yet.
> **Related:** [`PatchIt - Product Spec.md`](./PatchIt%20-%20Product%20Spec.md) (the bible), [`PatchIt - Process Log.md`](./PatchIt%20-%20Process%20Log.md) (per-slice decisions).

---

## At-a-glance

| # | Slice | Status | Depends on |
|---|-------|--------|------------|
| 0 | Repo scaffolding | done | - |
| 1 | Spring Boot skeleton + Flyway baseline | pending | 0 |
| 2 | React + Vite skeleton + theme tokens | pending | 0 |
| 3 | Auth (Spring Security) | pending | 1, 2 |
| 4 | Asset model (continuously owned assets) | pending | 3 |
| 5 | Remediation tasks ingestion | pending | 4 |
| 6 | Remediation Kanban (ticket lifecycle) | pending | 5 |
| 7 | SLA tracking and breach alerts | pending | 6 |
| 8 | The verification loop (re-test and close) | pending | 6 |
| 9 | Risk over time (historical asset view) | pending | 4, 6 |
| 10 | Posture metrics export (`posture-metrics.json`) | pending | 9 |
| 11 | Deploy + server hardening | pending | 10 |

**Likely deferred (honesty, not commitment):** live ingestion scheduling, live network sync with JudgeIt or GaugeIt, backward status updates to JudgeIt, real-time multi-engineer collaboration.

The slice numbers mirror PLogIt's structure deliberately, so the two codebases read in parallel. The actual scope of each slice is decided when that slice is started, because the open items in `Suite - To Be Scoped.md` shape the data model and the API contracts.

---

## Slice 0: Repo scaffolding (done)

**Scope:** The repo skeleton, with no application code.

**Files:**
- `.gitignore`, `.gitattributes`, `.editorconfig`
- `.env.example` (documented placeholders, no real secrets)
- `docker-compose.yml` (dev, profile trick so a bare `docker compose up` only starts Postgres)
- `docker-compose.prod.yml` (prod, loopback ports, optional Caddy)
- `Caddyfile` (reverse proxy and auto-TLS template)
- `.github/workflows/ci.yml` (Semgrep and Trivy blocking, file-existence guards, SHA-pinned actions)
- `README.md` (product-facing)
- Empty `backend/` and `frontend/` dirs (`.gitkeep`)

**Done:** The scaffolding is in place. CI is green from day one (the backend and frontend jobs skip cleanly until their code exists, and the scanners run immediately).

---

## Slice 1: Spring Boot skeleton + Flyway baseline (pending)

**Scope:** Spring Boot boots, connects to Postgres, Flyway runs migrations, and `/api/health` works.

**What gets built:**
- `pom.xml` (Spring Boot 3.5.16, JPA, Security, Flyway, Validation, Lombok)
- `application.yml` and dev and prod profiles
- The main application class at `io.muzoo.ssc.patchit`
- A `HealthController` (`/api/health`)
- A temporary `SecurityConfig` (only `/api/health` public)
- An empty Flyway migration directory (the schema arrives when the asset and ticket data models are scoped)
- A multi-stage `Dockerfile` (non-root runtime user)
- A context-load test

**Pattern to name:** Repository (DIP), once entities exist.

**Depends on scoping:** none for this slice. The skeleton proves the pipeline works before any data model is decided.

---

## Slice 2: React + Vite skeleton + theme tokens (pending)

**Scope:** The frontend boots, the theme system is in place, and it is wired to nothing yet.

**What gets built:**
- `package.json` (React 18, Vite 6, TypeScript, Tailwind 3.4, ESLint 9 flat config, TanStack Query, react-router-dom)
- The Vite, TypeScript, Tailwind, PostCSS, and ESLint config files
- `index.html`
- A theme system via CSS variables (light and dark, matching the suite's visual consistency with PLogIt)
- An `AppShell` layout with a theme toggle
- A Login placeholder page
- An API client wrapper (apiFetch with `credentials: include`)
- A Vite proxy that puts `/api` on the same origin as the SPA in development
- A multi-stage `Dockerfile` (build on Node, serve on Nginx as a non-root user)
- An `nginx.conf` for the in-container SPA static server

**Depends on scoping:** none for this slice.

---

## Slice 3: Auth (Spring Security) (pending)

**Scope:** Real auth end-to-end. Register, login, logout, `/api/auth/me`. Session cookies (httpOnly, Secure, SameSite), BCrypt, CSRF token wired for the SPA.

**Depends on scoping:** the user and role model for PatchIt. PLogIt has per-engagement roles (leader, member). PatchIt may have global roles (engineer, lead engineer) or team-scoped roles, or both. This is an open item.

---

## Slice 4: Asset model (continuously owned assets) (pending)

**Scope:** Assets are first-class entities, owned continuously by the blue team. This is the worldview difference from PLogIt (engagement-bounded) and JudgeIt (finding-bounded).

**Depends on scoping:** the asset data model (section 3 of `Suite - To Be Scoped.md`), and how an asset maps to multiple findings over time.

---

## Slice 5: Remediation tasks ingestion (pending)

**Scope:** An ingestion endpoint that accepts a `remediation-tasks.json` from JudgeIt and creates remediation tickets tied to the specific assets, starting the SLA clocks.

**Depends on scoping:** the `remediation-tasks.json` schema (section 2.2 of `Suite - To Be Scoped.md`), and the ticket data model.

---

## Slice 6: Remediation Kanban (ticket lifecycle) (pending)

**Scope:** A workflow board built for patching. Columns are Triage, In Progress, Awaiting Re-test, Resolved, and Risk Accepted. Each ticket carries the SLA clock from JudgeIt.

**Depends on scoping:** the Kanban transition rules (the legal moves between columns).

---

## Slice 7: SLA tracking and breach alerts (pending)

**Scope:** Alerts and countdowns driven by the deadlines JudgeIt set. Breaches surface on the dashboard.

**Depends on scoping:** the SLA clock model and the breach logic.

---

## Slice 8: The verification loop (re-test and close) (pending)

**Scope:** When an engineer marks a ticket as fixed, the system flags it for a re-test by the pentester or auditor to verify the patch before the ticket formally closes.

**Depends on scoping:** the re-test request shape and the resolution path.

---

## Slice 9: Risk over time (historical asset view) (pending)

**Scope:** Open criticals, SLA breaches, recurring findings on the same asset. The blue team's historical view.

**Depends on scoping:** the trend model.

---

## Slice 10: Posture metrics export (pending)

**Scope:** The `posture-metrics.json` export. This is the contract PatchIt owns and GaugeIt consumes.

**Depends on scoping:** the `posture-metrics.json` schema (section 2.3 of `Suite - To Be Scoped.md`), and the cycle aggregation model.

---

## Slice 11: Deploy + server hardening (pending)

**Scope:** Deploy PatchIt to a server with SSL and a domain. The deploy is environment-specific and is done by whoever hosts the project. This slice covers the documentation and the production Compose verification, not the actual server provisioning.

**Depends on:** Slice 10.

---

*End of first-pass Build Plan. The slices are a starting point, not a commitment. Each slice is scoped in detail when it is started.*


## 2026 readiness gates and first work package
1. Confirm JudgeIt's schema, IDs, asset×finding cardinality and import fixtures before writing the ticket model.
2. Choose stable asset identity, ticket lifecycle, retest evidence requirements and risk acceptance with expiry and audit.
3. Define SLA/MTTR calculation methodology (clock start, business calendar, pauses, reopen) and the posture export schema with denominator/time window.
4. Verify complete code, CI, real HTTP tests and a round-trip fixture before declaring the app functioning. No app code exists currently.
