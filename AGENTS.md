# PatchIt Builder Lead: persistent instructions

**Model-agnostic:** The user chooses the Session Lead model outside the repository and optionally supplies SUBAGENT_MODEL for subagents. These instructions do not require a specific provider, model family, or coding platform.

This is independent `Edison3060/PatchIt`. Root is the implementation; the `planning/RES-application-plan/` copy preserves the suite specs, current research, rules and original 12-phase 240-JR roadmap. Read the mirrored `PatchIt Workspace/Rules to Follow/Master Prompt.md`.

**First every session:** read `docs/junior-execution/BUILDER-LEAD-PROMPT.md`, `SESSION-PROTOCOL.md`, `SESSION-INDEX.md`, `STEP-REGISTER.md`, `STEP-LOG.md`, `SESSION-HANDOFF.md`, `DECISIONS.md`, original mapped phase file and actual repo state. Owner sets SESSION_NUMBER, USE_SUBAGENTS, SUBAGENT_MODEL.

Each fresh development session covers exactly ten JRs and ends with the owner sign-off checklist. Prefer real coding subagents if enabled; if unavailable, Lead implements directly. Verify actual tests and security. After every JR update tracker + append log + update handoff + commit/push to phase branch. Pair session halves into one original 20-JR phase branch/PR. Merge only after accepted gates. Never modify other apps, bypass required checks, or deploy production without separate approval. When owner decision required, recommend option before asking, do not guess protected policy.

## Owner-approved execution defaults for upcoming sessions

The Lead **chooses and executes its recommended routine approach** instead of requesting follow-up prompts. The owner has pre-authorized reasonable reversible design choices for each selected ten-JR session. Do not stop simply because a sister application is unfinished. Implement and test a provisional, versioned, replaceable JSON adapter or fixture using the best available sibling source/spec evidence; record every unverified assumption in `docs/junior-execution/INTEGRATION-ASSUMPTIONS.md` and link it from STEP-LOG. Do not mistake mocked integration for real producer/consumer validation or claim a required gate passed when it did not. Preserve mandatory auth, privacy, data-integrity and CI safeguards, and seek approval only for genuine unsafe/irreversible protected operations.

At session end, report **READY / READY WITH PROVISIONAL INTEGRATION / NOT READY**, say explicitly whether the owner may start the next numbered session, and then stop. The current owner-specific priority rules appear at the top of `docs/junior-execution/SESSION-PROTOCOL.md` and take precedence over older routine-approval or sibling-dependency blockage instructions.
