# PatchIt Session 22 review

Session 22 covers JR-211–JR-220 on `work/patchit-phase-11`. Phase 11 is in draft PR #11, stacked on unmerged Phase 10 PR #10 at `0544daf148519ae68bed24e9303012af80ae2990`. The resumed run started at `0eadde420a5da323b5ceb68aa1007139406141be` with the first nine JR checkpoints already pushed.

| JR | Status | Evidence |
|---|---|---|
| JR-211 | DONE | CI and dependency source inventory |
| JR-212 | IN REVIEW | CI and scanner contract and fixtures |
| JR-213 | IN REVIEW | Pinned CI jobs, scanner inputs, build images and npm lockfile |
| JR-214 | IN REVIEW | Local build passed. Hosted build evidence pending |
| JR-215 | IN REVIEW | Fail-closed local aggregate and Semgrep cases. Required GitHub checks remain unverified |
| JR-216 | DONE | Telemetry and accessibility source inventory |
| JR-217 | IN REVIEW | Bounded telemetry and risk disclosure contract |
| JR-218 | IN REVIEW | Scoped telemetry and keyboard disclosure implementation |
| JR-219 | IN REVIEW | Authenticated positive trace and mobile disclosure |
| JR-220 | IN REVIEW | Cross-tenant denial redaction, sampling, keyboard recovery and locale regression |

## Local verification on 2026-11-30

- `mvn -B -ntp -f backend/pom.xml test` exited 0 with 76 passes, zero failures or errors, and one skipped post-restore check from Session 21. OpenJDK 21.0.13.1, Maven 3.9.14, disposable PostgreSQL 17.12, Flyway V1–V19, Chromium Headless Shell 143.0.7499.0 and Playwright 1.57.0. Enabled the seven guarded loopback database fixtures and the Chromium fixtures. Six real browser scenarios passed. Session 21's separately restored database was absent on this run. Its recovery evidence remains in the Session 21 review.
- The two-tenant authorization fixture produced an empty HTTP 404 with `Cache-Control: no-store` for a foreign ticket. The response supplied a server-generated UUID matched by the sampled rejection event. The test found none of the synthetic request markers, session cookie, secret or checked identifiers in ticket telemetry. The database fingerprint held across rejected operations, including ticket and audit rows. Successful detail read retained the original JudgeIt finding ID.
- A deterministic clock and 100 same-minute rejections produced 100 counter increments, one sampled event and one threshold warning. The next minute produced a fresh sample. All 16 meter series use fixed label values.
- A 320 px Chromium viewport received a real HTTP 404 through the local browser fixture. The alert was available to accessibility APIs, audit and risk details were absent, and the Back button was reachable and operable by keyboard. The following authorized read succeeded. Ticket revision and audit count matched the values before the scenario. An earlier Chromium run exposed a real `en-US@posix` rendering exception. The deadline now retries formatting with the environment's default locale when the given locale is invalid. The existing local time zone and source UTC instant stay visible. The denial fixture was adjusted to await keyboard focus and exercise both initial React reads consistently.
- `npm ci --ignore-scripts`, `npm test`, `npm run lint`, and `VITE_API_BASE_PATH=/api npm run build` exited 0 with Node 24.22.3 and npm 11.19.1. All 34 Node tests passed. The built CSS contained the risk disclosure focus rule. `npm audit --audit-level=high --json` exited 0 and reported zero advisories for the installed lockfile.
- `sh scripts/test_ci_gate.sh` exited 0 after one pass and seven gate refusals. `sh scripts/test_domain.sh`, seven inherited offline scripts (Sessions 04, 05, 06, 07 and 08) and seven contract scripts (Sessions 11, 13, 14, 15, 16, 19 and 20) passed. The Session 20 checker passed all six Python cases when given the application-generated synthetic PostgreSQL bytes.
- Earlier attempts were recorded separately from the passing run. Maven initially lacked the JDK compiler files and then used a stale dependency proxy. After the compiler and proxy were corrected, a test compilation error exposed that the registry could not be used in try-with-resources. Two browser runs then exposed the locale error and a keyboard focus race in the test fixture. The final run passed after those fixes.

## Phase exit

[Hosted run 46272097191](https://github.com/Edison3060/PatchIt/actions/runs/46272097191) at the inherited head reported failed build, security scan and phase-gate jobs. The job list had no steps, logs were unavailable and the run had zero artifacts. Prior Semgrep fixture evidence remains in CI-EVIDENCE.md. A completed Trivy scan, successful hosted artifact checks, required merge enforcement and independent review are open. Keep Phase 11 draft.

The operator alert destination, retention, manual screen-reader testing and authorized public risk or evidence controls still require approval. Carry evidence custody, historical Flyway V2 validation, production TLS, supported PostgreSQL 16 recovery and the signed JudgeIt and GaugeIt handoff decisions forward. Phase 10 acceptance remains open. The tested source change is limited to locale formatting. The remaining changes are tests and evidence. Revert the JR-220 checkpoint on the draft phase branch if rollback is needed.

Readiness is READY WITH PROVISIONAL INTEGRATION for separately initiated Session 23, JR-221–JR-230. Stack Phase 12 on this unmerged Phase 11 branch. Start with the JudgeIt actual sample inventory and retain signed handoff, independent review and release gates.
