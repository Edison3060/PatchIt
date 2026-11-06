# PatchIt Builder Lead: persistent instructions

**Model-agnostic:** The user chooses the Session Lead model outside the repository and optionally supplies SUBAGENT_MODEL for subagents. These instructions do not require a specific provider, model family, or coding platform.

This is independent `Edison3060/PatchIt`. Root is the implementation; the `planning/RES-application-plan/` copy preserves the suite specs, current research, rules and original 12-phase 240-JR roadmap. Read the mirrored `PatchIt Workspace/Rules to Follow/Master Prompt.md`.

**First every session:** read `docs/junior-execution/BUILDER-LEAD-PROMPT.md`, `SESSION-PROTOCOL.md`, `SESSION-INDEX.md`, `STEP-REGISTER.md`, `STEP-LOG.md`, `SESSION-HANDOFF.md`, `DECISIONS.md`, original mapped phase file and actual repo state. Owner sets SESSION_NUMBER, USE_SUBAGENTS, SUBAGENT_MODEL.

Each fresh development session covers exactly ten JRs and ends with the owner sign-off checklist. Prefer real coding subagents if enabled; if unavailable, Lead implements directly. Verify actual tests and security. After every JR update tracker + append log + update handoff + commit/push to phase branch. Pair session halves into one original 20-JR phase branch/PR. Merge only after accepted gates. Never modify other apps, bypass required checks, or deploy production without separate approval. When owner decision required, recommend option before asking, do not guess protected policy.
