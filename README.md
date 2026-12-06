# Resolve

A vulnerability remediation and asset-tracking web application for security operations and engineering teams. It ingests finalized findings from **Rescore**, links them to enrolled production assets and owner teams, tracks remediation tickets through SLA-bound workflows and independent retest verification, and exports closed-period monthly posture snapshots downstream.

Resolve is stage 3 of the **RES Suite**, a four-application security operations suite:

```mermaid
flowchart LR
    A["1. Research (Pentest Logging)\ncapture activity\n+ evidence pack"] -->|"JSON export"| B["2. Rescore (Audit & Triage)\nCVSS v4.0, findings,\nPDF reports"]
    B -->|"rescore-remediation/1"| C["3. Resolve (Remediation)\nassets, tickets, SLAs,\nretest verification"]
    C -->|"resolve-posture-export/0"| D["4. Result (Executive Posture)\nKPIs, compliance controls,\nboard briefs"]
```

- **Live suite**: [Research](https://research.weilong.dev) | [Rescore](https://rescore.weilong.dev) | [Resolve](https://resolve.weilong.dev) | [Result](https://result.weilong.dev)

<p align="center">
  <img src=".github/assets/login.png" width="900" alt="Resolve sign-in page with email authentication and light/dark theme toggle" />
</p>

## What it does

Resolve turns audit findings into accountable engineering work with durable asset ownership, optimistic-concurrency ticket state transitions, and verifiable closure evidence.

### 1. Remediation import from Rescore

Administrators upload `rescore-remediation/1` JSON bundles exported from **Rescore**. Resolve validates the contract, CVSS v3.1/v4.0 vectors, severity ratings, and UTC SLA deadlines, journals the raw payload with a SHA-256 digest, and stages records for explicit asset linking so findings are never silently attached to the wrong system.

<p align="center">
  <img src=".github/assets/imports.png" width="900" alt="Resolve Imports workspace showing Rescore remediation bundle ingestion, staged findings, and asset linking" />
</p>

### 2. Asset inventory and team ownership

Teams enroll assets with a canonical `externalKey`, display label, lowercase environment (`prod`, `staging`, `dev`), aliases, and owning team. Assets can be retired with a recorded reason while keeping historical ticket lineage intact.

<p align="center">
  <img src=".github/assets/assets.png" width="900" alt="Resolve Asset Inventory showing enrolled production and staging assets with environment badges and ownership" />
</p>

### 3. Remediation board, SLAs, and independent verification

Linked findings become remediation tickets tracked across five columns (`Triage`, `In Progress`, `Awaiting Retest`, `Resolved`, `Risk Accepted`). Every state transition uses optimistic locking (`expectedRevision`) to prevent race conditions, records work notes or proposed fixes, tracks SLA deadlines and escalations, and requires explicit verification (`PASSED` or `FAILED`) or time-bounded risk acceptance with a written rationale.

<p align="center">
  <img src=".github/assets/board.png" width="900" alt="Resolve Remediation Board showing ticket columns across Triage, In Progress, Awaiting Retest, Resolved, and Risk Accepted" />
</p>

| State | Allowed next states | Notes |
|---|---|---|
| `TRIAGE` | `IN_PROGRESS`, `RISK_ACCEPTED` | Created from a verified asset-linked finding |
| `IN_PROGRESS` | `AWAITING_RETEST`, `RISK_ACCEPTED` | Engineering records work notes and proposed fix |
| `AWAITING_RETEST` | `RESOLVED` (`PASSED`), `IN_PROGRESS` (`FAILED`) | Independent verification outcome required |
| `RESOLVED` | Reopen on recurrence | Counts toward verified remediation MTTR |
| `RISK_ACCEPTED` | Expiring exception | Requires written rationale and expiry tracking |

### 4. Monthly posture export to Result

For any completed UTC calendar month, Resolve computes a point-in-time posture snapshot: eligible asset and ticket denominators, explicit exclusions (unenrolled and retired assets), open tickets by severity, verified closures, SLA breaches, and mean verified remediation time. It exports the result as a SHA-256-identified **`resolve-posture-export/0` JSON** file for [Result](https://result.weilong.dev).

<p align="center">
  <img src=".github/assets/posture-export.png" width="900" alt="Resolve Posture Export view for downloading monthly resolve-posture-export/0 JSON snapshots for Result" />
</p>

## Architecture

Resolve consists of a React and Vite SPA (`frontend/`) and a Spring Boot REST API (`backend/`) backed by PostgreSQL 16 with Flyway migrations, served under a single origin.

```mermaid
flowchart TD
    Browser["Browser\nReact SPA (Vite + Tailwind)"] -->|"same-origin HTTPS"| Proxy
    Proxy["Caddy (optional TLS profile) or host proxy\nautomatic HTTPS, SPA + /api routes"] --> Frontend["Frontend container\n(nginx, non-root)"]
    Proxy --> Backend["Backend (Spring Boot)\nSpring Security (session + CSRF)\nApiSafetyFilter, JDBC, Flyway"]
    Backend --> DB[("PostgreSQL 16")]
```

## Tech stack

| Area | Technology |
|---|---|
| Backend | Spring Boot 4.1.2, Java 21, Maven, Spring JDBC |
| Persistence | PostgreSQL 16, Flyway migrations |
| Security | Spring Security, `HttpOnly`/`Secure`/`SameSite=Lax` session cookies, CSRF header token, BCrypt, `ApiSafetyFilter` rate limiting and payload caps |
| Contracts | Native `rescore-remediation/1` importer (CVSS 3.1 and 4.0) and `resolve-posture-export/0` exporter |
| Frontend | React 19.2, Vite 7.3, TypeScript 5.9, Tailwind CSS 3.4 |
| Containers and TLS | Multi-stage non-root Docker images (digest-pinned), optional Caddy HTTPS profile |
| CI/CD | GitHub Actions with PostgreSQL tests, Playwright browser checks, recovery drill, Semgrep SAST, Trivy scans, SSH CD |

## Security

- **Strict tenant isolation**: Every import batch, asset, team, ticket, activity note, and posture aggregation query is tenant-scoped on the server (`ActiveMembership`).
- **Rate limiting and request safety**: `ApiSafetyFilter` runs after `ForwardedHeaderFilter` (honoring trusted proxy headers) and enforces per-IP rate limits (`429 Too Many Requests`), JSON payload size caps, and safe error responses.
- **CSRF and browser defenses**: Synchronizer CSRF tokens (`X-CSRF-TOKEN`) are enforced on all mutating endpoints. Nginx serves strict CSP, `X-Frame-Options: DENY`, and `server_tokens off`.
- **Optimistic concurrency and auditability**: Ticket transitions require `expectedRevision` to prevent lost updates, and all imports and posture snapshots carry SHA-256 content digests.

## Running it locally

Docker and Docker Compose are the only prerequisites:

```bash
# 1. Configure environment variables
cp .env.example .env
# Edit .env and set POSTGRES_PASSWORD and APP_SESSION_SECRET

# 2. Start PostgreSQL, backend, and frontend
docker compose --profile app up --build
```

- Frontend: `http://127.0.0.1:5173`
- Backend API: `http://127.0.0.1:8080`
- PostgreSQL: `127.0.0.1:5432`

For direct local development, run `docker compose up -d db`, then `mvn spring-boot:run` in `backend/` and `npm install && npm run dev` in `frontend/`.

## Production HTTPS

Enable the opt-in Caddy `tls` profile in `.env` on your deployment host:

```dotenv
APP_ENABLE_TLS=true
APP_DOMAIN=resolve.example.com
ACME_EMAIL=admin@example.com
```

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml --profile app --profile tls up -d --build
```

If an external host proxy handles TLS, keep `APP_ENABLE_TLS=false` and forward `/api/*` unchanged to the loopback backend port and all other routes to the frontend nginx container.

## Continuous integration

Every push runs Semgrep SAST, frontend unit tests and Vite build, Playwright browser and container checks (on `main`), full backend PostgreSQL integration tests, a database backup/restore recovery drill, Trivy vulnerability/secret/misconfiguration scans, and SSH host-key pinned deployment on `main`.

## Project layout

| Path | Description |
|---|---|
| `backend/` | Spring Boot API, Rescore importer, asset/ticket/SLA/posture services, Flyway migrations, tests |
| `frontend/` | React 19 + Vite 7 + TypeScript + Tailwind CSS SPA |
| `contracts/` | JSON contract definitions for remediation ingestion and posture export |
| `docker-compose.yml` / `docker-compose.prod.yml` | Development and production Compose stacks |
| `Caddyfile` | Optional production HTTPS proxy and security headers |
| `.env.example` | Documented environment template |
| `scripts/` | Recovery rehearsal, verification, and test scripts |
| `.github/workflows/ci.yml` | CI/CD pipeline (tests, Playwright, Semgrep, Trivy, SSH CD) |
