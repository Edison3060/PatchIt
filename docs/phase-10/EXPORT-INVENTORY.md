# Posture export producer inventory

Phase 10 starts this increment at commit `2b51ce121224d24c47fcb9541058a6ceda224bea`. The recursive source tree contains the JDBC-backed `PosturePopulationService`, `PostureAggregationService`, two internal schemas and the older stand-alone `PostureMetricsAdapter`. It contains neither a PostgreSQL-backed export service nor a download controller.

The PatchIt Product Spec and Suite Handoff Contracts assign aggregate-only offline JSON to PatchIt. The session 19 ledger determines the whole UTC month, denominators, exclusions, verified closure, reopening, observed SLA breaches, exposure and risk exceptions. Existing internal projections do not constitute a published file contract.

JudgeIt [draft PR #10](https://github.com/Edison3060/JudgeIt/pull/10) has a producer-owned remediation candidate and a synthetic compatibility projection. The actual signed tenant binding and finalized source handoff are pending. PatchIt must retain imported finding IDs internally. The export has aggregate-level provenance and omits individual source records. GaugeIt [draft PR #8](https://github.com/Edison3060/GaugeIt/pull/8) expects its own synthetic dialect. PatchIt and GaugeIt owners must approve the publication and consumption contract, trust binding, disclosure and replay policy under DEC-08 and INT-003.

Phase 09 remains draft in PR #9. Phase 10 PR #10 stacks on it. Inspection found no workflow definition in the Phase 10 tree and zero check runs at its head. Rollback of this inventory is a development-branch revert.
