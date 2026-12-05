# PatchIt frontend candidate (Session06, not production ready)

React19/Vite7/TypeScript implements a **provisional** same-origin session sign-in and read-only authenticated tenant board placeholder. `/login` is public; `/board` is shown only after server `/api/auth/me` returns a strict valid session projection. Roles shown in UI do not grant authorization and no asset/ticket mutation controls are enabled while DEC-03 is unsigned. Unauthenticated deep links redirect to sign-in; expired/invalid sessions fail closed. This is not a verified running application.

To test in a disposable HTTPS environment: configure `VITE_API_BASE_PATH=/api`, provision backend and PostgreSQL accounts outside this repo, check Flyway V2 migration history first, install vetted dependencies and produce a reviewed lockfile, then run `npm test`, `npm run build`, `npm run lint`, and real two-tenant authenticated HTTP/browser keyboard/phone checks. Session06 source has no installed lockfile and has not passed full build/lint/browser. Node22 source-only tests passed 20 cases, but mock fetch/static cases are NOT actual Spring authorization, accessibility verification or database tests.

Vite rewrites only `/api/actuator/health` to `/actuator/health`; `/api/auth/*` and tenant routes keep their prefix. nginx mirrors those paths in its production-candidate config, but configuration is **not deployed or end-to-end tested**. `frontend/Dockerfile` currently does not ensure reproducible locked dependencies; do not release before CI/security review.

More evidence: `docs/phase-03/REACT-NAV-IMPLEMENTATION.md`, `REACT-NAV-HAPPY-EVIDENCE.md`, `REACT-NAV-NEGATIVE-EVIDENCE.md`, `SESSION-06-REVIEW.md`. Previous health shell was replaced by the login/board placeholder; previous health API unit tests remain.
