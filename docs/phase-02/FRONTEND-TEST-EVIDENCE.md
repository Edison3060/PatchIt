# JR-039/040 frontend shell test evidence (2026-11-08)

Local environment: Node22.16.0, npm10.9.2, global TypeScript5.8.3, OpenJDK21.0.12.1, Python3.13/jsonschema4.26.0.

- sh scripts/test_session04_offline.sh => exit0: 15 Java DTO constructor checks, 3 schema fixtures (one ACCEPT, two REJECT), four Node health-client tests.
- npm --prefix frontend test => exit0, four Node tests: valid same-origin response, eight missing/hostile API path inputs, six malformed/non-UP/secret responses, HTTP/network failure.
- tsc --noEmit --strict --target ES2022 --module ESNext --lib ES2022,DOM frontend/src/api/health.ts => exit0, standalone API module only.
- npm --prefix frontend run build => exit2: React/Vite dependencies/types not installed (observed before Vite typings correction). FAIL, not build evidence.
- npm --prefix frontend run lint => exit127: eslint not found. FAIL.
- mvn test, PostgreSQL/Flyway, Compose, browser render, actual HTTP health, CI security checks and real sibling interoperability => NOT RUN; required tools/services/dependencies unavailable.

Tests use synthetic fixtures and injected fetch only; no real server or authenticated tenant service. Missing-env/invalid API response must show unavailable/configuration error and zero fabricated ticket/metric rows, currently checked at API-client level but not rendered in a browser.

Mandatory phase gate: pin and audit package dependencies with package-lock and npm ci, run npm build/lint, Docker/PostgreSQL/Maven/HTTP/browser accessibility and tenant/CSRF security tests. No merge, deploy or real GaugeIt/JudgeIt compatibility claim. Owner PatchIt. Rollback only draft Phase02 source.
