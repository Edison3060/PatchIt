# Session 18 review

Phase 09 continues from `dba46e66541af5414c21f489a5778d83fa2bcb8f` and stacks on unmerged Phase 08 at `c441d591182be3b2620265f608df90389b41018f`. [Draft PR #9](https://github.com/Edison3060/PatchIt/pull/9)

| JR | Status | Evidence |
|---|---|---|
| JR-171 | DONE | Verified the existing tenant read, stable identity, ownership, association history and missing asset views. |
| JR-172 | IN REVIEW | Versioned inventory and detail projections with valid and invalid fixtures. |
| JR-173 | IN REVIEW | Default-disabled administrator list and detail, bounded history and stable UUID navigation. |
| JR-174 | IN REVIEW | Real HTTP returned the correct team, state, stable ID, alias, source finding ID and history. |
| JR-175 | IN REVIEW | Ambiguous alias search stayed in-tenant. Foreign and unknown IDs matched the same empty 404. Revocation returned 401. |
| JR-176 | DONE | Catalogued the board limit, current controls, missing pagination and keyboard/reflow criteria. |
| JR-177 | IN REVIEW | Versioned filter and cursor contract with valid and invalid ticket pages. |
| JR-178 | IN REVIEW | Server-side counts, stable sort, shared controls and explicit stale-page recovery. |
| JR-179 | IN REVIEW | Traversed 126 matching tickets in six pages. Chromium filtered, paged and navigated assets by keyboard at 320 CSS pixels. |
| JR-180 | IN REVIEW | Malformed, mismatched, foreign and vanished cursors returned safe errors. Chromium verified stale-page feedback and retry, bidirectional tabbing, measured contrast and reflow at 280 CSS pixels. |

## Reproduction

- Compile backend and test sources with ECJ 3.42.0 on OpenJDK 21.0.13.1 using `-21 -g -parameters -proc:none -encoding UTF-8`. Use Spring Boot 4.1.2 and the POM-managed versions on the runtime classpath. The compiler reported three inherited warnings.
- Run JUnit Console 6.0.3 from `backend` using `execute --class-path <classes,resources,dependencies> --scan-class-path=<classes> --details summary`. Enable the existing four disposable loopback PostgreSQL test URL variables and supply `PATCHIT_TEST_CHROMIUM` and `PATCHIT_TEST_PLAYWRIGHT`. The suite passed 64/64, with six Chromium 158.0.8127.0 scenarios and zero skips. The database was PostgreSQL 16.13 with Flyway 12.4.0 and migrations V1–V19.
- The new large-set HTTP test used 126 in-tenant tickets and a separate tenant. The read left revision and audit records unchanged. HTTP tests observed 400 for malformed cursor and empty 409 for changed sort, foreign tenant and missing anchor. A disposable synthetic legacy anchor was removed to simulate the missing row.
- From `frontend`, `npm test` passed 34/34 on Node 24.22.3. `npm run build` and `npm run lint` passed. The five Session 11, 13, 14, 15 and 16 contract scripts and eleven inherited smoke scripts passed. The Java smoke scripts used the installed Java compiler module with source and target 21.
- Maven first failed resolving the Spring Boot parent directly. A retry via a loopback mirror remained in dependency resolution. The evidence above comes from direct compilation and JUnit execution.
- The browser test measured the contrast of the filter text and focus outline. It checked live status and alert roles, reflow and forward/backward tab order. Assistive-technology and independent accessibility review remain open. [WCAG 2.2 reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow) · [Keyboard trap](https://www.w3.org/WAI/WCAG22/Understanding/no-keyboard-trap.html) · [Status messages](https://www.w3.org/WAI/WCAG22/Understanding/status-messages.html) · [Text contrast](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html)

## Phase gate and handoff

The two expanded views default to disabled and require an active tenant administrator. Ticket search also needs both preview switches. Existing unfiltered board grants and transition controls retain their Phase 09 behavior. The new projections read local data with no migration or external JSON contract change. A Git revert rolls back the draft changes.

Phase 08 and Phase 09 remain pending. Relevant gates include DEC-03/04/07, signed JudgeIt tenant binding, approved evidence custody and retention, legacy retest reconciliation, authoritative SLA and risk policies, GaugeIt methodology, historical V2 checksums, production TLS, required CI and independent security review.

The next independent assignment may begin with provisional integration after the controller records Session 19, JR-181–JR-190. When separately initiated, Phase 10 stacks on this unmerged Phase 09 branch. Begin with the posture metrics population and window inventory under the original roadmap.
