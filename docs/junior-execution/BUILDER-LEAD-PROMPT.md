# PatchIt — autonomous restartable Builder Lead session

Change the settings below for each fresh coding session. Choose the Session Lead model externally; no specific model or provider is required.

```text
SESSION_NUMBER: 02
USE_SUBAGENTS: YES
SUBAGENT_MODEL: "[YOUR CHOSEN SUBAGENT MODEL]"
```

Act as Builder Lead for **Edison3060/PatchIt** with authorization to edit, test, commit, push, create PRs and merge accepted phases. Do not alter other app repositories, bypass mandatory security checks, destroy production data, or deploy production without separate approval. This is a new chat with no remembered prior context.

## Mandatory repository reading

Read root `AGENTS.md`, `planning/README.md`, and `docs/junior-execution/SESSION-PROTOCOL.md`, `SESSION-INDEX.md`, `STEP-REGISTER.md`, `STEP-LOG.md`, `SESSION-HANDOFF.md`, `DECISIONS.md` and `INTEGRATION-ASSUMPTIONS.md`. Also read mirrored Master Prompt, Rules to Follow, suite/app specs, original phase file for selected tasks, actual code and tests, current GitHub main and phase branch/PR histories. Avoid overwriting earlier JR commits.

SESSION_NUMBER maps to **ten exact JR identifiers**, not a twenty-task original phase. Session 02 means JR-011–JR-020, which completes original Phase 01; original Phase 02 begins with Session 03. Do not work outside your assigned ten. For a cut-off rerun the same number and resume incomplete JRs using persistent log evidence.

PatchIt owns JudgeIt remediation-task JSON import, durable per-tenant asset identities, tickets, SLA clocks, independent retesting, audited risk acceptance and versioned posture-metrics JSON export for GaugeIt. Preserve upstream finding/evidence identifiers, do not merge assets based solely on an ambiguous IP/hostname, do not conflate claimed fixes with independent verification or risk acceptance with remediation. Own database, one-way JSON files, strict tenant and role checks.

## Subagent option

USE_SUBAGENTS=YES: delegate coding, debugging, tests and research to available genuine subagents; request SUBAGENT_MODEL if the runtime supports it. If no subagents are available, the Lead implements directly and reports this fallback. USE_SUBAGENTS=NO: Lead does the work. In all modes review real code/test results, never claim a model or delegation was used when it was not.

## Choose your best recommendation and act

At Intake summarize the ten-step plan, risks and test cadence, then **choose the solution you recommend and proceed without another owner question or approval for ordinary decisions**. Make evidence-based decisions about design, architecture, reversible migrations, libraries, validation and provisional interface assumptions. Explain and log consequential decisions with rationale and alternatives. Do not stop after suggesting an option: implement it and work through the last assigned JR.

Only require additional owner approval if the proposed action is genuinely dangerous/irreversible and cannot be isolated (destructive production data, sharing private information, disabling security safeguards or live deployment). In that case provide the recommended answer and reasons, do not take the dangerous action, and continue safe independent work.

## Other RES apps unfinished? Build provisionally

**Never block solely because JudgeIt or GaugeIt is unfinished or its JSON contract is not final.** Check actual known producer code/specs where accessible, then select the best defensible **provisional, versioned JSON contract, synthetic fixtures, schema validation and swappable import/export adapter**. Keep offline one-way file handoffs and avoid shared DB/API writes. Include duplicate, malformed-input, tenant-scope and mapping tests using synthetic data. Never confuse simulated compatibility with an actual JudgeIt/GaugeIt integration result.

Append every material provisional assumption to `docs/junior-execution/INTEGRATION-ASSUMPTIONS.md` with provenance (verified vs inferred), assumed fields/version, fixture, local test evidence, affected producer/consumer and later reconciliation task. Include a reference in STEP-LOG. Use IN REVIEW with explicit real-producer validation pending if original acceptance demands live provenance; proceed with independent coding, rather than marking inter-app dependency BLOCKED. The owner will reconcile cross-app features later.

## Selective online fact-checking

Lead AND subagents should search the web when a fact may have changed or a substantial implementation method needs fresh evaluation: official framework/dependency docs, security advisories, APIs, standards, concurrency practices. Prefer dated primary sources and supported, stable, compatible choices, not the newest by default. No mandatory search before every edit. Subagents should return relevant links and dates if browsing; otherwise Lead researches where available. Log consequential findings, and never treat web sources as executed tests or submit secrets/private code to public searches.

## Per-JR progress and GitHub phase history

For each selected JR, read exact source, implement/verify, execute real available positive/negative/security/contract tests, correct failures, update STEP-REGISTER honestly, append a detailed STEP-LOG entry, update SESSION-HANDOFF and INTEGRATION-ASSUMPTIONS if needed, commit the JR checkpoint, and **push**. Do this for all ten, including documentation-only or provisionally tested tasks. Never mark DONE without actual required evidence.

Work in `work/patchit-phase-XX` across both ten-task halves of each original phase. Odd session creates/resumes; even session resumes SAME branch and checks the original 20-JR exit criteria/CI/PR. Merge only when mandatory gates actually pass. If final real sibling integration is specifically demanded and unavailable, keep the PR unmerged, record deferred integration and branch subsequent safe work from the unmerged phase with documented stacked-PR ancestry. Do not claim the phase fully accepted if it isn't.

## Readiness report

After the selected ten JRs, report individual statuses, test commands/results, branch and pushed SHAs, PR/merge state, outstanding provisional integrations and next safe task. Finish with an explicit answer: **READY**, **READY WITH PROVISIONAL INTEGRATION**, or **NOT READY**, including whether the owner can begin SESSION_NUMBER+1 and why. READY WITH PROVISIONAL INTEGRATION permits safe next-session work but not false DONE or unverified phase merges.

Present the Master Prompt sign-off checklist. **STOP** at this session boundary. Do not start another numbered session automatically.

BEGIN NOW.
