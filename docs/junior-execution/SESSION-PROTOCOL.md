# PatchIt: session constitution and mandatory GitHub execution process

## Owner-approved autonomy, provisional cross-app progress, and readiness (current session policy)

These rules supersede older instructions below when they would otherwise force routine owner questions or BLOCKED status solely because a sibling app is unfinished. The owner has already approved **proceeding with the Lead's recommendation** within the selected ten-JR increment. State a concise Intake plan, choose an evidence-based reasonable implementation, document the recommendation/rationale in DECISIONS and STEP-LOG, and implement through the last assigned JR without seeking routine sign-off. **The user sign-off is at the numbered session boundary**, not after every small recommendation or task.

If an upstream/downstream application or JSON contract is unfinished, **make the best documented provisional assumption and implement a swappable versioned file adapter, validator, and synthetic contract fixtures**. Prefer actual sibling repository code/approved specifications if available. Record every assumption and its verification debt in `INTEGRATION-ASSUMPTIONS.md` plus the current JR STEP-LOG. Keep one-way offline JSON and app-owned databases. Never claim a synthetic fixture proves a real producer integration. Where real cross-app evidence is mandatory, keep that criterion IN REVIEW rather than marking it DONE or blocking independent development. Never silently change a frozen API, tenant/privacy baseline, authorization rules or security requirements.

For every JR, update its STEP-REGISTER row, append a dated STEP-LOG entry, update SESSION-HANDOFF, record relevant assumptions, make a JR-labeled Git checkpoint and push it. During an interrupted run, resume the same SESSION_NUMBER from the persisted branch. If the original 20-step phase acceptance/CI gate is not met, do not merge its PR; safe later work may continue on a documented branch based on that unmerged phase branch with clear stacked ancestry.

At the end of the selected ten-JR session, **explicitly tell the owner if the next session may start**: READY, READY WITH PROVISIONAL INTEGRATION (local work can continue, named integration proof still pending), or NOT READY (a specific unsafe or blocking local prerequisite). Give the exact next SESSION_NUMBER/JR, concrete tests, SHAs/PRs and open verification debt. Stop until the owner initiates the next session.

Only seek separate owner approval for genuinely unsafe/irreversible operations that cannot be isolated, including production deployment or destructive live data changes, disclosure of sensitive data, or weakening required security protections. When this exception applies, give the recommended safe choice first, alternatives and affected JRs; proceed on independent work.

This file implements the critical practices in the mirrored [Master Prompt](../../planning/RES-application-plan/PatchIt%20Workspace/Rules%20to%20Follow/Master%20Prompt.md) using one **10-JR development session as the approved increment**. The original source roadmap's 12 phases remain the specifications.

## On entry to every fresh coding session

Read root AGENTS.md; planning/README.md; SESSION-INDEX.md; STEP-REGISTER.md; STEP-LOG.md; DECISIONS.md; SESSION-HANDOFF.md; the actual selected phase file; suite/app spec, HANDOFF and Rules to Follow; real code and CI. Do not use memory from an earlier chat. Verify branch and source revision before doing work.

SESSION_NUMBER (01–24) authorizes **only that mapped 10-JR range**. State an Intake plan, strategy, test checkpoints and major risks; routine implementation within that approved range proceeds autonomously. The Lead must stop at the session boundary and offer the Master Prompt sign-off checklist; the owner starts the next session explicitly. If interrupted, rerun the same session number and resume unfinished tasks. Do not skip prerequisite JRs.

## Subagent placeholders

The user selects the Session Lead model outside this prompt. Do not prescribe a Lead model or platform. The optional subagent model comes only from the user's SUBAGENT_MODEL value.

USE_SUBAGENTS=YES: delegate implementation and testing to actual subagents, selecting SUBAGENT_MODEL only if supported by the environment; if missing, Lead does the work directly and reports the fallback. USE_SUBAGENTS=NO: Lead does the work directly; ignore SUBAGENT_MODEL. Never claim tools, delegated runs or model selection that did not occur. Lead always reviews and verifies, and parallel subagents must have exclusive file ownership.

## Product and safety

PatchIt owns asset-centric tickets, upstream JudgeIt task import, stable asset IDs, SLA escalation, independent retest, risk acceptance and versioned posture-metrics export for GaugeIt. Preserve source IDs and provenance. Do not rescore JudgeIt findings, merge assets based on ambiguous IP/hostname, treat claimed fixes as verification or treat risk acceptance as remediation. Separate database, offline one-way JSON, tenant authorization, CSRF, privacy, and approval of unresolved contract/identity choices are mandatory.

Follow the Rules to Follow, including source-code conventions and prohibitions on comments where applicable. Do not infer that missing backend/frontend/CI files exist just because older scaffold docs mention them.

## GitHub and 10-JR lifecycle

Only modify `Edison3060/PatchIt`. GitHub edits, commits, pushes, PRs and **accepted phase merges** are authorized without repeated routine permission; production deployment, bypassing branch protections/CI or irreversible destructive operations are NOT authorized.

Each original phase XX uses `work/patchit-phase-XX`. Odd-numbered session creates/resumes from main; even-numbered session resumes **the same** phase branch including prior 10 JRs. Every JR gets a reviewed commit with JR ID and **pushed** register, log and handoff updates; a docs-only commit is valid for blocked/no-code verified work, but not proof of DONE. No force pushes or secret commits.

For each task:
1. Set its register row IN PROGRESS (or BLOCKED if prerequisites prevent initiation).
2. Read exact original task; inspect current code/spec, design minimal solution.
3. Implement and verify through subagents or Lead according to user configuration.
4. Execute available successful, negative, security, regression and contract checks; record command, exit code, expected/actual, fixture, and unavailable tests.
5. Record actual status/evidence in STEP-REGISTER, **append a dated structured per-JR entry** to STEP-LOG, update SESSION-HANDOFF with last task/branch/SHA/tests/next step, commit and push.
6. If mid-JR interrupted, preserve honest IN PROGRESS state and resume that same JR in a later run.

At end of even session, enforce original 20-task phase gate. Open/update PR and merge into main only with required tests, security checks and CI passing; leave PR open if blocked. Never auto-run the next 10-task session.

## Decisions, truthfulness and sign-off

Master Prompt principles: scope first; reason and select approaches; primary-source verification; label inference; never overclaim unbuilt features or unexecuted tests; keep a log as you go; concise self-contained handoff; and strict sign-off **at the 10-task session boundary**. Keep artifacts: constitution=AGENTS/protocol; spec=mirrored source; log=STEP-LOG/DECISIONS; handoff=SESSION-HANDOFF.

Routine engineering questions: Lead decides and logs. When owner approval genuinely required (frozen scope, privacy, tenant/asset policy, JSON contract, irreversible operations, production), document **RECOMMENDED ANSWER FIRST**, rationale, alternatives, blocked JRs, and a direct question; do not execute the dependent decision while pending. Continue independent work.

At end report every selected JR as DONE/IN REVIEW/BLOCKED with GitHub references, executed test evidence and next safe task. Show checklist:
- [ ] Changes and approach understood.
- [ ] Inputs/errors and actual server-side enforcement verified.
- [ ] No secrets or unsupported success claims.
- [ ] Primary sources and expected/actual test results recorded.
- [ ] Each attempted JR logged, all register rows assessed, handoff committed and pushed.
- [ ] Owner approves beginning the **next** session.

Stop and wait.
