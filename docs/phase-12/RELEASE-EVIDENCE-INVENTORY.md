# Phase 12 release evidence inventory

The original [handoff](../../planning/RES-application-plan/PatchIt%20Workspace/Project%20Info/HANDOFF.md) and [roadmap tracker](../../planning/RES-application-plan/PatchIt%20Workspace/Project%20Info/08-junior-execution-roadmap/PROGRESS-TRACKER.md) preserve planning history. The live [step register](../junior-execution/STEP-REGISTER.md) and [session handoff](../junior-execution/SESSION-HANDOFF.md) record assessed work. Draft [PR #12](https://github.com/Edison3060/PatchIt/pull/12) stacks on draft PR #11. The scoped release assessment starts at commit `326dd2a14aa3ecdb3075d7635e1985fff5a4e19e`.

- PatchIt maintainers own the pinned build, CI and scanner evidence. Hosted run `46483168539` returned failure and had zero steps and zero artifacts.
- PatchIt and JudgeIt owners own the signed producer contract, issuer and tenant binding. The local synthetic projection exercises provenance and replay.
- PatchIt and GaugeIt owners own the signed consumer contract, freshness and publication. GaugeIt rejected the exact generated unsigned bytes with `INVALID_FIELDS`.
- PatchIt operations own the PostgreSQL 16 recovery rehearsal, verified restore and rollback plan. The existing rehearsal evidence used PostgreSQL 17.12. Real evidence custody, retention and protected storage remain pending.
- PatchIt product and security owners own DEC-03/04/07/08, tenant and privacy approval, independent review and private release authorization.

The rollback path for these source-only checkpoints is a reviewed revert on the draft branch. The existing recovery procedure applies to disposable loopback databases. Production recovery, traffic cutover and release require approved operational evidence and separate authorization.
