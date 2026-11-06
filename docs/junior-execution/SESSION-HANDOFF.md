# PatchIt: self-contained latest JR/session handoff

This is a living continuation document. **Rewrite and push after every attempted JR**, not only at end of session. Initial state is unstarted, not an inference about historical scaffold quality.

| Field | Latest confirmed state |
|---|---|
| Active SESSION_NUMBER / mapped JR range | None, pending owner's chosen number |
| Original phase and A/B | Not started |
| Branch and last pushed SHA | main baseline; verify live head before execution |
| Last JR attempted and result | None |
| DONE / VERIFIED NO CHANGE tasks | None verified |
| IN PROGRESS / IN REVIEW / BLOCKED tasks | None recorded |
| Current PR and last accepted phase | None |
| Test commands, fixtures, expected/actual/exit | None run for JR execution |
| Migrations, source and JSON contracts changed | None evidenced |
| Owner decisions / recommendations pending | Consult DECISIONS.md and Suite - To Be Scoped |
| Current Master Prompt work phase | Intake |
| Exact next safe action | Start selected session at first unfinished eligible task |
| End-of-session sign-off | Pending |

## Restart procedure

Read root AGENTS.md, SESSION-PROTOCOL.md, SESSION-INDEX.md, STEP-REGISTER.md, STEP-LOG.md, DECISIONS.md, this HANDOFF, mirrored Master Prompt, suite/app specs and the original phase file. Check GitHub branch, pushed commits, PR and actual CI evidence. Do not use old chat memory.

## Previous session result

_No session has started._

## Next session

Only start a new session number after owner selection. If the prior session was interrupted, resume the same number and unfinished JR.
