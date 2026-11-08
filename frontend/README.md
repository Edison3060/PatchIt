# PatchIt frontend candidate (Session04, not production ready)

Read-only React19 / Vite7 / TypeScript status shell. There is no authenticated ticket/asset API yet. It intentionally shows no remediation counts or other fabricated data.

For local development with backend separately running: copy `.env.example` to `.env.local` (public `VITE_API_BASE_PATH=/api` only); install packages from vetted registry and generate/review a lockfile, then run `npm run dev`, `npm run lint`, `npm run build` and `npm test`. Vite proxies `/api/actuator/health` to local Spring at 127.0.0.1:8080. Production-candidate frontend nginx rewrites the same prefix to backend within Compose; local docker-compose app profile also needs PostgreSQL credentials, APP_SESSION_SECRET (32+ chars) and restricted APP_CORS_ORIGINS.

The client rejects absent/hostile API base paths and invalid/down/secret-leaking health response; network failures show an unavailable message, not fake metrics. Environment values with VITE_ are public browser build variables, never insert a secret. Existing backend requires non-placeholder secret and valid Postgres configuration at startup and currently only exposes public actuator health; other routes denied. No role grants, tenant API, CSRF token handling or persistent backend identity yet.

**Known limitations:** No package-lock.json generated (npm registry access unavailable), Dockerfile currently does npm install and lacks a reproducible locked build, no dependency audit or full lint/build/browser/Compose execution. User must not use either Dockerfile as a production release artifact before security review/CI and real environment testing. See docs/phase-02/FRONTEND-TEST-EVIDENCE.md and SESSION-04-REVIEW.md.
