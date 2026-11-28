# Posture population inventory

Phase 09 baseline: `6c3ba0c782450fd87e3ab28397fa673b2386dd95`. Phase 09 remains draft and unaccepted in PR #9.

| Input | Verified source | Dependency |
|---|---|---|
| Asset denominator | V1 assets, V5 enrolled identity, V8 retirement ledger | PatchIt owner to approve the cutoff population and legacy exclusions |
| Eligible tickets and severity | V1 unique asset/issuer/finding, V4 immutable source journal, V7 reviewed link and V9 exact binding | Signed JudgeIt source and tenant binding remain open |
| Closure and reopening | V10/V12 revisioned audit, V16/V17 retest and verification, V18 recurrence | Evidence custody, verified-close and reopen methodology require approval |
| SLA and risk | V15 observed breach records and pause intervals, V19 revision-scoped expiring risk exceptions | Clock, late observation and expiry policies remain provisional |
| Existing stand-alone export | PostureMetricsAdapter and contracts/patchit-posture-v0.schema.json, DEC-08 and INT-003 | Keep the old synthetic adapter intact. Its supplied denominator and point-in-time input cannot prove persisted history. |
| New internal posture projection | contracts/posture-metrics.schema.json and PostureAggregationService.java both returned 404 on the baseline | JR-182–JR-190 implement provisional local projection |
| Sibling evidence | JudgeIt Phase 10 PR #10 carries draft producer schema and a separate compatibility projection. GaugeIt Phase 09 PR #8 reports rejection of unsigned PatchIt draft and requires signed evidence. | GaugeIt/PatchIt owners must reconcile metrics, review the exact produced file, and approve disclosures |

GitHub contents and stacked PR inspection established the source inventory. No runtime claim derives from this survey.
